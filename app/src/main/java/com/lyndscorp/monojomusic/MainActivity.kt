package com.lyndscorp.monojomusic

import android.content.ComponentName
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.lyndscorp.monojomusic.data.ImportResult
import com.lyndscorp.monojomusic.data.MusicRepository
import com.lyndscorp.monojomusic.model.Playlist
import com.lyndscorp.monojomusic.model.Track
import com.lyndscorp.monojomusic.playback.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

private const val SETTINGS_FILE = "monojo_settings"

class MainActivity : ComponentActivity() {
    private lateinit var repository: MusicRepository
    private var controllerFuture: com.google.common.util.concurrent.ListenableFuture<MediaController>? = null
    private val progressHandler = Handler(Looper.getMainLooper())
    private val notificationArtworkData: ByteArray by lazy(LazyThreadSafetyMode.NONE) {
        resources.openRawResource(R.drawable.monojo_music_notification_logo).use { it.readBytes() }
    }

    var controller by mutableStateOf<MediaController?>(null)
        private set
    var libraryTracks by mutableStateOf<List<Track>>(emptyList())
        private set
    var playlists by mutableStateOf<List<Playlist>>(emptyList())
        private set
    var currentTrack by mutableStateOf<Track?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var playbackPosition by mutableLongStateOf(0L)
        private set
    var playbackDuration by mutableLongStateOf(0L)
        private set
    var shuffleEnabled by mutableStateOf(false)
        private set
    var repeatMode by mutableIntStateOf(Player.REPEAT_MODE_OFF)
        private set
    var isImporting by mutableStateOf(false)
        private set

    var themeMode by mutableStateOf("system")
        private set
    var accentName by mutableStateOf("yellow")
        private set
    var playbackSpeed by mutableFloatStateOf(1f)
        private set
    var pauseOnOutputChange by mutableStateOf(true)
    var useTrackArtworkInNotification by mutableStateOf(true)
        private set

    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data ?: return@registerForActivityResult
        val uris = buildList {
            data.clipData?.let { clip ->
                for (index in 0 until clip.itemCount) add(clip.getItemAt(index).uri)
            }
            if (isEmpty()) data.data?.let(::add)
        }.distinct()
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            }
            importUris(uris)
        }
    }

    private var artworkTarget: Pair<String, Long>? = null
    private val artworkLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data ?: return@registerForActivityResult
        val target = artworkTarget ?: return@registerForActivityResult
        lifecycleScope.launch {
            runCatching {
                val fileName = withContext(Dispatchers.IO) { repository.importArtwork(uri) }
                withContext(Dispatchers.IO) {
                    if (target.first == "track") repository.setTrackArtwork(target.second, fileName)
                    else repository.setPlaylistArtwork(target.second, fileName)
                }
                refreshLibrary()
            }.onFailure {
                Toast.makeText(this@MainActivity, "No se pudo guardar la imagen", Toast.LENGTH_LONG).show()
            }
        }
        artworkTarget = null
    }

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncPlaybackState()
        }
    }

    private val progressTicker = object : Runnable {
        override fun run() {
            syncPlaybackState()
            progressHandler.postDelayed(this, 450L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = MusicRepository(this)
        readSettings()
        refreshLibrary()
        connectPlaybackService()

        setContent {
            MonojoTheme(themeMode = themeMode, accentName = accentName) {
                MonojoRoot(activity = this)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        progressHandler.removeCallbacks(progressTicker)
        progressHandler.post(progressTicker)
    }

    override fun onStop() {
        progressHandler.removeCallbacks(progressTicker)
        super.onStop()
    }

    override fun onDestroy() {
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onDestroy()
    }

    private fun connectPlaybackService() {
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val connected = future.get()
                controller = connected
                connected.addListener(playerListener)
                connected.setPlaybackSpeed(playbackSpeed)
                syncPlaybackState()
            }.onFailure {
                Toast.makeText(this, "No se pudo iniciar el reproductor", Toast.LENGTH_LONG).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun syncPlaybackState() {
        val player = controller ?: return
        val mediaId = player.currentMediaItem?.mediaId
        currentTrack = mediaId?.toLongOrNull()?.let { id -> libraryTracks.firstOrNull { it.id == id } }
        isPlaying = player.isPlaying
        playbackPosition = player.currentPosition.coerceAtLeast(0L)
        playbackDuration = player.duration.takeIf { it > 0L && it != androidx.media3.common.C.TIME_UNSET } ?: 0L
        shuffleEnabled = player.shuffleModeEnabled
        repeatMode = player.repeatMode
    }

    fun refreshLibrary() {
        if (!::repository.isInitialized) return
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.tracks() to repository.playlists()
            }
            libraryTracks = result.first
            playlists = result.second
            syncPlaybackState()
        }
    }

    fun chooseAudioFiles() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(
                "audio/mpeg", "audio/mp4", "audio/aac", "audio/flac", "audio/wav",
                "audio/ogg", "audio/opus", "audio/x-wav", "audio/*"
            ))
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        importLauncher.launch(intent)
    }

    private fun importUris(uris: List<android.net.Uri>) {
        lifecycleScope.launch {
            isImporting = true
            val result = withContext(Dispatchers.IO) { repository.importFiles(uris) }
            isImporting = false
            refreshLibrary()
            val message = when {
                result.imported > 0 && result.failures.isEmpty() -> "${result.imported} archivo(s) importado(s)"
                result.imported > 0 -> "${result.imported} importado(s); ${result.failures.size} no se pudieron importar"
                else -> result.failures.firstOrNull() ?: "No se ha podido importar ningún archivo"
            }
            Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
        }
    }

    fun playQueue(queue: List<Track>, startIndex: Int = 0, shuffle: Boolean = false) {
        val player = controller
        if (player == null) {
            Toast.makeText(this, "El reproductor todavía se está iniciando", Toast.LENGTH_SHORT).show()
            return
        }
        val available = queue.filter { repository.audioFile(it).isFile }
        if (available.isEmpty()) {
            Toast.makeText(this, "No hay archivos disponibles para reproducir", Toast.LENGTH_SHORT).show()
            return
        }
        val selected = queue.getOrNull(startIndex)
        val index = if (selected == null) 0 else available.indexOfFirst { it.id == selected.id }.coerceAtLeast(0)
        val items = available.map { track ->
            val artworkData = if (useTrackArtworkInNotification) {
                repository.artworkFile(track.artworkFileName)
                    ?.takeIf { it.isFile && it.length() > 0L }
                    ?.let { file -> runCatching { file.readBytes() }.getOrNull() }
                    ?: notificationArtworkData
            } else {
                notificationArtworkData
            }
            val metadata = MediaMetadata.Builder()
                .setTitle(track.title)
                .setArtist(track.artist)
                .setAlbumTitle(track.album)
                .setArtworkData(artworkData, null)
                .build()
            MediaItem.Builder()
                .setMediaId(track.id.toString())
                .setUri(repository.audioFile(track).toURI().toString())
                .setMediaMetadata(metadata)
                .build()
        }
        player.setMediaItems(items, index, 0L)
        player.shuffleModeEnabled = shuffle
        player.prepare()
        player.play()
        syncPlaybackState()
    }

    fun togglePlayback() {
        controller?.let { player ->
            if (player.isPlaying) player.pause() else player.play()
            syncPlaybackState()
        }
    }

    fun stopPlayback() {
        controller?.let { player ->
            player.pause()
            player.stop()
            player.clearMediaItems()
        }
        syncPlaybackState()
    }

    fun skipNext() {
        controller?.seekToNextMediaItem()
        syncPlaybackState()
    }

    fun skipPrevious() {
        controller?.seekToPreviousMediaItem()
        syncPlaybackState()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
        playbackPosition = positionMs.coerceAtLeast(0L)
    }

    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
        syncPlaybackState()
    }

    fun cycleRepeatMode() {
        val player = controller ?: return
        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        syncPlaybackState()
    }

    fun updatePlaybackSpeed(speed: Float) {
        playbackSpeed = speed.coerceIn(0.5f, 2f)
        controller?.setPlaybackSpeed(playbackSpeed)
        getSharedPreferences(SETTINGS_FILE, MODE_PRIVATE).edit()
            .putFloat("playback_speed", playbackSpeed).apply()
    }

    fun updateThemeMode(value: String) {
        themeMode = value
        getSharedPreferences(SETTINGS_FILE, MODE_PRIVATE).edit().putString("theme_mode", value).apply()
    }

    fun updateAccentName(value: String) {
        accentName = value
        getSharedPreferences(SETTINGS_FILE, MODE_PRIVATE).edit().putString("accent", value).apply()
    }

    fun updatePauseOnOutputChange(value: Boolean) {
        pauseOnOutputChange = value
        getSharedPreferences(SETTINGS_FILE, MODE_PRIVATE).edit()
            .putBoolean("pause_on_output_change", value).apply()
    }

    fun updateUseTrackArtworkInNotification(value: Boolean) {
        useTrackArtworkInNotification = value
        getSharedPreferences(SETTINGS_FILE, MODE_PRIVATE).edit()
            .putBoolean("notification_use_track_artwork", value).apply()
    }

    fun chooseTrackArtwork(track: Track) {
        artworkTarget = "track" to track.id
        artworkLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        })
    }

    fun choosePlaylistArtwork(playlist: Playlist) {
        artworkTarget = "playlist" to playlist.id
        artworkLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        })
    }

    fun artworkPath(fileName: String?): String? = repository.artworkFile(fileName)?.absolutePath

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { repository.createPlaylist(name.trim()) }
            refreshLibrary()
        }
    }

    fun addTracksToPlaylist(playlistId: Long, tracks: List<Track>) {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                repository.addTracksToPlaylist(playlistId, tracks.map { it.id })
            }
            refreshLibrary()
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { repository.removeTrackFromPlaylist(playlistId, trackId) }
            refreshLibrary()
        }
    }

    fun renamePlaylist(playlistId: Long, name: String) {
        if (name.isBlank()) return
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { repository.renamePlaylist(playlistId, name.trim()) }
            refreshLibrary()
        }
    }

    fun deletePlaylist(playlistId: Long) {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { repository.deletePlaylist(playlistId) }
            refreshLibrary()
        }
    }

    fun loadPlaylistTracks(playlistId: Long, callback: (List<Track>) -> Unit) {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { repository.playlistTracks(playlistId) }
            callback(result)
        }
    }

    fun removeFromLibrary(track: Track) {
        if (controller?.currentMediaItem?.mediaId == track.id.toString()) {
            controller?.stop()
            controller?.clearMediaItems()
        }
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { repository.deleteTrack(track) }
            refreshLibrary()
        }
    }

    private fun readSettings() {
        val prefs = getSharedPreferences(SETTINGS_FILE, MODE_PRIVATE)
        if (!prefs.getBoolean("yellow_default_migrated", false)) {
            if (prefs.getString("accent", null) == null || prefs.getString("accent", null) == "violet") {
                prefs.edit().putString("accent", "yellow").apply()
            }
            prefs.edit().putBoolean("yellow_default_migrated", true).apply()
        }
        themeMode = prefs.getString("theme_mode", "system") ?: "system"
        accentName = prefs.getString("accent", "yellow") ?: "yellow"
        playbackSpeed = prefs.getFloat("playback_speed", 1f)
        pauseOnOutputChange = prefs.getBoolean("pause_on_output_change", true)
        useTrackArtworkInNotification = prefs.getBoolean("notification_use_track_artwork", true)
    }
}

private enum class MainTab(val label: String) {
    HOME("Inicio"), LIBRARY("Biblioteca"), PLAYLISTS("Playlists"), SETTINGS("Ajustes")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonojoRoot(activity: MainActivity) {
    var tab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var selectedPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var playlistTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var showPlayer by remember { mutableStateOf(false) }
    var showLicense by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var showDeleteTrack by remember { mutableStateOf<Track?>(null) }
    var showAddTracks by remember { mutableStateOf(false) }
    val snackbarHost = remember { SnackbarHostState() }


    BackHandler(enabled = showPlayer || selectedPlaylist != null) {
        if (showPlayer) showPlayer = false
        else selectedPlaylist = null
    }

    LaunchedEffect(selectedPlaylist?.id) {
        val playlist = selectedPlaylist ?: return@LaunchedEffect
        activity.loadPlaylistTracks(playlist.id) { playlistTracks = it }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            TopAppBar(
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                        Text("MONOJO", fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                        Text("MUSIC", fontSize = 10.sp, letterSpacing = 3.sp, color = MaterialTheme.colorScheme.primary)
                    }
                },
                navigationIcon = {
                    if (selectedPlaylist != null && tab == MainTab.PLAYLISTS) {
                        IconButton(onClick = { selectedPlaylist = null }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = activity::chooseAudioFiles, enabled = !activity.isImporting) {
                        Icon(Icons.Default.Add, contentDescription = "Importar música")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHost) },
        bottomBar = {
            Column {
                activity.currentTrack?.let { track ->
                    MiniPlayer(
                        track = track,
                        isPlaying = activity.isPlaying,
                        position = activity.playbackPosition,
                        duration = activity.playbackDuration,
                        onOpen = { showPlayer = true },
                        onToggle = activity::togglePlayback,
                        onNext = activity::skipNext,
                        onClose = activity::stopPlayback,
                        artworkPath = activity::artworkPath
                    )
                }
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    MainTab.entries.forEach { item ->
                        val icon = when (item) {
                            MainTab.HOME -> Icons.Default.Home
                            MainTab.LIBRARY -> Icons.Default.LibraryMusic
                            MainTab.PLAYLISTS -> Icons.Default.QueueMusic
                            MainTab.SETTINGS -> Icons.Default.Settings
                        }
                        NavigationBarItem(
                            selected = tab == item,
                            onClick = {
                                tab = item
                                if (item != MainTab.PLAYLISTS) selectedPlaylist = null
                            },
                            icon = { Icon(icon, contentDescription = item.label) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (tab) {
                MainTab.HOME -> HomeScreen(
                    tracks = activity.libraryTracks,
                    playlists = activity.playlists,
                    importing = activity.isImporting,
                    artworkPath = activity::artworkPath,
                    onImport = activity::chooseAudioFiles,
                    onPlayAll = { activity.playQueue(activity.libraryTracks) },
                    onPlayTrack = { track -> activity.playQueue(activity.libraryTracks, activity.libraryTracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)) },
                    onOpenLibrary = { tab = MainTab.LIBRARY },
                    onOpenPlaylists = { tab = MainTab.PLAYLISTS }
                )
                MainTab.LIBRARY -> LibraryScreen(
                    tracks = activity.libraryTracks,
                    onPlay = { activity.playQueue(activity.libraryTracks, it) },
                    onRemove = { showDeleteTrack = it },
                    onChooseArtwork = activity::chooseTrackArtwork,
                    artworkPath = activity::artworkPath
                )
                MainTab.PLAYLISTS -> {
                    if (selectedPlaylist == null) {
                        PlaylistsScreen(
                            playlists = activity.playlists,
                            onCreate = { showCreatePlaylist = true },
                            onOpen = { selectedPlaylist = it },
                            onChooseArtwork = activity::choosePlaylistArtwork,
                            artworkPath = activity::artworkPath
                        )
                    } else {
                        PlaylistDetailScreen(
                            playlist = selectedPlaylist!!,
                            tracks = playlistTracks,
                            allTracks = activity.libraryTracks,
                            onPlay = { index -> activity.playQueue(playlistTracks, index) },
                            onPlayRandom = { activity.playQueue(playlistTracks, 0, shuffle = true) },
                            onChooseArtwork = activity::choosePlaylistArtwork,
                            artworkPath = activity::artworkPath,
                            onAddTracks = { showAddTracks = true },
                            onRemoveTrack = { track ->
                                activity.removeTrackFromPlaylist(selectedPlaylist!!.id, track.id)
                                playlistTracks = playlistTracks.filterNot { it.id == track.id }
                            },
                            onRename = { name -> activity.renamePlaylist(selectedPlaylist!!.id, name) },
                            onDelete = {
                                activity.deletePlaylist(selectedPlaylist!!.id)
                                selectedPlaylist = null
                            }
                        )
                    }
                }
                MainTab.SETTINGS -> SettingsScreen(activity, onShowLicense = { showLicense = true })
            }
        }
    }

    if (activity.isImporting) {
        // El indicador queda en la interfaz mientras se copian los archivos al almacenamiento privado.
    }

    if (showCreatePlaylist) {
        NameDialog(
            title = "Nueva playlist",
            confirmLabel = "Crear",
            onDismiss = { showCreatePlaylist = false },
            onConfirm = { name -> activity.createPlaylist(name); showCreatePlaylist = false }
        )
    }

    if (showAddTracks && selectedPlaylist != null) {
        val availableTracks = activity.libraryTracks.filterNot { libraryTrack ->
            playlistTracks.any { playlistTrack -> playlistTrack.id == libraryTrack.id }
        }
        AddTracksDialog(
            tracks = availableTracks,
            onDismiss = { showAddTracks = false },
            onConfirm = { selected ->
                activity.addTracksToPlaylist(selectedPlaylist!!.id, selected)
                playlistTracks = (playlistTracks + selected).distinctBy { it.id }
                showAddTracks = false
            }
        )
    }

    showDeleteTrack?.let { track ->
        AlertDialog(
            onDismissRequest = { showDeleteTrack = null },
            title = { Text("Quitar canción") },
            text = { Text("Se eliminará «${track.title}» de Monojo Music y se borrará la copia almacenada dentro de la aplicación.") },
            confirmButton = {
                TextButton(onClick = { activity.removeFromLibrary(track); showDeleteTrack = null }) {
                    Text("Eliminar")
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteTrack = null }) { Text("Cancelar") } }
        )
    }

    if (showLicense) {
        LicenseDialog(onDismiss = { showLicense = false })
    }

    if (showPlayer && activity.currentTrack != null) {
        ModalBottomSheet(
            onDismissRequest = { showPlayer = false },
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { }
        ) {
            FullPlayer(
                track = activity.currentTrack!!,
                isPlaying = activity.isPlaying,
                position = activity.playbackPosition,
                duration = activity.playbackDuration,
                shuffle = activity.shuffleEnabled,
                repeatMode = activity.repeatMode,
                artworkPath = activity::artworkPath,
                onToggle = activity::togglePlayback,
                onNext = activity::skipNext,
                onPrevious = activity::skipPrevious,
                onSeek = activity::seekTo,
                onShuffle = activity::toggleShuffle,
                onRepeat = activity::cycleRepeatMode
            )
        }
    }
}

@Composable
private fun HomeScreen(
    tracks: List<Track>,
    playlists: List<Playlist>,
    importing: Boolean,
    artworkPath: (String?) -> String?,
    onImport: () -> Unit,
    onPlayAll: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenPlaylists: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Tu música.\nTus reglas.", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
            Text("Un espacio para escuchar sin conexión, sin anuncios y sin depender de nadie.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("TU COLECCIÓN OFFLINE", fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Text("Todo lo que importes se queda en este dispositivo.", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Button(
                    onClick = onImport,
                    enabled = !importing,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
                ) {
                    if (importing) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("Importando…")
                    } else {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Importar canciones")
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Canciones", tracks.size.toString(), Icons.Default.MusicNote, Modifier.weight(1f), onOpenLibrary)
            StatCard("Playlists", playlists.size.toString(), Icons.Default.QueueMusic, Modifier.weight(1f), onOpenPlaylists)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Añadido recientemente", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Tu música más nueva", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onOpenLibrary) { Text("Ver todo") }
        }

        if (tracks.isEmpty()) {
            EmptyState(
                icon = Icons.Default.AudioFile,
                title = "Tu biblioteca está vacía",
                description = "Importa MP3, FLAC, WAV y otros archivos de audio para empezar."
            )
        } else {
            tracks.take(4).forEach { track ->
                SimpleTrackCard(track = track, artworkPath = artworkPath, onClick = { onPlayTrack(track) })
            }
            OutlinedButton(onClick = onPlayAll, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Reproducir toda la biblioteca")
            }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LibraryScreen(
    tracks: List<Track>,
    onPlay: (Int) -> Unit,
    onRemove: (Track) -> Unit,
    onChooseArtwork: (Track) -> Unit,
    artworkPath: (String?) -> String?
) {
    var search by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf("Recientes") }
    var sortMenu by remember { mutableStateOf(false) }
    val visible = remember(tracks, search, sort) {
        val filtered = tracks.filter {
            it.title.contains(search, ignoreCase = true) ||
                it.artist.contains(search, ignoreCase = true) ||
                it.album.contains(search, ignoreCase = true)
        }
        when (sort) {
            "Título" -> filtered.sortedBy { it.title.lowercase(Locale.getDefault()) }
            "Artista" -> filtered.sortedBy { it.artist.lowercase(Locale.getDefault()) }
            else -> filtered.sortedByDescending { it.dateAdded }
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text("Biblioteca", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
        Text("${tracks.size} canciones guardadas en este dispositivo", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text("Buscar canciones, artistas o álbumes") },
            shape = RoundedCornerShape(18.dp)
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            Text("Ordenar por", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Box {
                TextButton(onClick = { sortMenu = true }) { Text(sort) }
                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                    listOf("Recientes", "Título", "Artista").forEach { option ->
                        DropdownMenuItem(text = { Text(option) }, onClick = { sort = option; sortMenu = false })
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Text("${visible.size} resultados", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        }

        if (visible.isEmpty()) {
            EmptyState(
                icon = Icons.Default.LibraryMusic,
                title = if (tracks.isEmpty()) "Todavía no hay canciones" else "No hay coincidencias",
                description = if (tracks.isEmpty()) "Usa el botón + para importar música desde tu móvil." else "Prueba con otro título, artista o álbum."
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 20.dp)) {
                items(visible, key = { it.id }) { track ->
                    val originalIndex = tracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                    TrackRow(track = track, onClick = { onPlay(originalIndex) }, onRemove = { onRemove(track) }, onChooseArtwork = onChooseArtwork, artworkPath = artworkPath)
                }
            }
        }
    }
}

@Composable
private fun PlaylistsScreen(
    playlists: List<Playlist>,
    onCreate: () -> Unit,
    onOpen: (Playlist) -> Unit,
    onChooseArtwork: (Playlist) -> Unit,
    artworkPath: (String?) -> String?
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Tus playlists", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                Text("Colecciones hechas por ti", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = onCreate, shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Nueva")
            }
        }
        Spacer(Modifier.height(18.dp))
        if (playlists.isEmpty()) {
            EmptyState(
                icon = Icons.Default.QueueMusic,
                title = "Crea tu primera playlist",
                description = "Agrupa canciones para viajes, entrenamientos o cualquier momento."
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(playlists, key = { it.id }) { playlist ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onOpen(playlist) },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(54.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                ArtworkImage(filePath = artworkPath(playlist.artworkFileName), fallbackIcon = Icons.Default.Album, modifier = Modifier.fillMaxSize())
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(playlist.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${playlist.trackCount} canciones", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { onChooseArtwork(playlist) }) {
                                Icon(Icons.Default.Tune, contentDescription = "Cambiar imagen de ${playlist.name}")
                            }
                            Icon(Icons.Default.PlayArrow, contentDescription = "Abrir playlist", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistDetailScreen(
    playlist: Playlist,
    tracks: List<Track>,
    allTracks: List<Track>,
    onPlay: (Int) -> Unit,
    onPlayRandom: () -> Unit,
    onChooseArtwork: (Playlist) -> Unit,
    artworkPath: (String?) -> String?,
    onAddTracks: () -> Unit,
    onRemoveTrack: (Track) -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("PLAYLIST", style = MaterialTheme.typography.labelSmall, letterSpacing = 2.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(playlist.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("${tracks.size} canciones", color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f))
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Opciones", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(text = { Text("Cambiar imagen") }, onClick = { menuExpanded = false; onChooseArtwork(playlist) })
                            DropdownMenuItem(text = { Text("Cambiar nombre") }, onClick = { menuExpanded = false; showRename = true })
                            DropdownMenuItem(text = { Text("Eliminar playlist") }, onClick = { menuExpanded = false; onDelete() })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { if (tracks.isNotEmpty()) onPlay(0) },
                        enabled = tracks.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Reproducir")
                    }
                    OutlinedButton(
                        onClick = onPlayRandom,
                        enabled = tracks.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Shuffle, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Aleatorio")
                    }
                }
                OutlinedButton(
                    onClick = onAddTracks,
                    enabled = allTracks.any { libraryTrack -> tracks.none { it.id == libraryTrack.id } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            allTracks.isEmpty() -> "Importa canciones para añadirlas"
                            allTracks.all { libraryTrack -> tracks.any { it.id == libraryTrack.id } } -> "Todas las canciones ya están añadidas"
                            else -> "Añadir canciones de la biblioteca"
                        }
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        if (tracks.isEmpty()) {
            EmptyState(Icons.Default.MusicNote, "Esta playlist está vacía", "Añade canciones de tu biblioteca para empezar.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(tracks, key = { it.id }) { track ->
                    TrackRow(track = track, onClick = { onPlay(tracks.indexOf(track)) }, onRemove = { onRemoveTrack(track) }, removeLabel = "Quitar de playlist", onChooseArtwork = { }, artworkPath = artworkPath)
                }
            }
        }
    }

    if (showRename) {
        NameDialog(
            title = "Cambiar nombre",
            initialValue = playlist.name,
            confirmLabel = "Guardar",
            onDismiss = { showRename = false },
            onConfirm = { onRename(it); showRename = false }
        )
    }
}

@Composable
private fun SettingsScreen(activity: MainActivity, onShowLicense: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column {
            Text("Ajustes", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            Text("Configura Monojo Music a tu manera", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        SettingsGroup(title = "APARIENCIA", icon = Icons.Default.Tune) {
            Text("Tema", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("system" to "Sistema", "dark" to "Oscuro", "light" to "Claro").forEach { (value, label) ->
                    FilterChip(selected = activity.themeMode == value, onClick = { activity.updateThemeMode(value) }, label = { Text(label) })
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Color de acento", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf("yellow", "violet", "blue", "green", "orange", "pink").forEach { name ->
                    val color = accentColor(name)
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).background(color)
                            .clickable { activity.updateAccentName(name) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (activity.accentName == name) {
                            Text("✓", color = if (name == "yellow") Color(0xFF171500) else Color.White, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }

        SettingsGroup(title = "REPRODUCCIÓN", icon = Icons.Default.GraphicEq) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Velocidad", fontWeight = FontWeight.SemiBold)
                    Text("${String.format(Locale.getDefault(), "%.2f", activity.playbackSpeed)}×", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("0,5× — 2×", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            }
            Slider(
                value = activity.playbackSpeed,
                onValueChange = activity::updatePlaybackSpeed,
                valueRange = 0.5f..2f,
                steps = 14
            )
            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Portada en la notificación", fontWeight = FontWeight.SemiBold)
                    Text(
                        if (activity.useTrackArtworkInNotification)
                            "Muestra la imagen de la canción. Si no tiene, muestra el icono de Monojo Music."
                        else
                            "Muestra siempre el icono de Monojo Music.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(
                    checked = activity.useTrackArtworkInNotification,
                    onCheckedChange = activity::updateUseTrackArtworkInNotification
                )
            }
            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Pausar al cambiar de salida", fontWeight = FontWeight.SemiBold)
                    Text("Evita que la música salte al altavoz al desconectar los auriculares.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = activity.pauseOnOutputChange, onCheckedChange = activity::updatePauseOnOutputChange)
            }
        }

        SettingsGroup(title = "ALMACENAMIENTO", icon = Icons.Default.LibraryMusic) {
            Text("Los archivos se copian al almacenamiento privado de Monojo Music.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("No se necesita conexión a Internet ni permiso para leer toda tu biblioteca multimedia.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Para liberar espacio, elimina canciones desde Biblioteca.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        SettingsGroup(title = "SOBRE MONOJO MUSIC", icon = Icons.Default.MusicNote) {
            Text("Monojo Music para Android", fontWeight = FontWeight.Bold)
            Text("Versión 1.0.0 · Software libre · GPL-3.0-or-later", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Reproducción local mediante AndroidX Media3. Sin anuncios, analítica ni servicios en la nube.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Copyright © 2026 David Baña Szymaniak", color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onShowLicense) { Text("Ver texto completo de GNU GPL v3") }
        }
    }
}

@Composable
private fun LicenseDialog(onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val licenseText = remember {
        runCatching {
            context.assets.open("LICENSE").bufferedReader().use { it.readText() }
        }.getOrElse { "No se ha podido cargar el archivo LICENSE." }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("GNU General Public License v3") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                Text(licenseText, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}

@Composable
private fun SettingsGroup(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, style = MaterialTheme.typography.labelLarge)
            }
            content()
        }
    }
}

@Composable
private fun MiniPlayer(
    track: Track,
    isPlaying: Boolean,
    position: Long,
    duration: Long,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    artworkPath: (String?) -> String?
) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).clickable(onClick = onOpen)) {
        LinearProgressIndicator(
            progress = { if (duration > 0L) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f },
            modifier = Modifier.fillMaxWidth().height(2.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                ArtworkImage(filePath = artworkPath(track.artworkFileName), fallbackIcon = Icons.Default.MusicNote, modifier = Modifier.fillMaxSize())
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(track.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
            IconButton(onClick = onToggle) {
                Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = if (isPlaying) "Pausar" else "Reproducir")
            }
            IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, contentDescription = "Siguiente") }
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "Cerrar reproductor") }
        }
    }
}

@Composable
private fun FullPlayer(
    track: Track,
    isPlaying: Boolean,
    position: Long,
    duration: Long,
    shuffle: Boolean,
    repeatMode: Int,
    artworkPath: (String?) -> String?,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit
) {
    var draggingPosition by remember(track.id) { mutableFloatStateOf(position.toFloat()) }
    LaunchedEffect(position) {
        draggingPosition = position.toFloat()
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 26.dp).padding(top = 28.dp, bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text("REPRODUCIENDO AHORA", style = MaterialTheme.typography.labelSmall, letterSpacing = 2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(
            Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(34.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            ArtworkImage(filePath = artworkPath(track.artworkFileName), fallbackIcon = Icons.Default.Album, modifier = Modifier.fillMaxSize())
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(track.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(track.artist, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (track.album.isNotBlank()) Text(track.album, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Slider(
                value = draggingPosition.coerceIn(0f, duration.coerceAtLeast(1L).toFloat()),
                onValueChange = { draggingPosition = it },
                onValueChangeFinished = { onSeek(draggingPosition.toLong()) },
                valueRange = 0f..duration.coerceAtLeast(1L).toFloat()
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(draggingPosition.toLong()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatTime(duration), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onShuffle) {
                Icon(Icons.Default.Shuffle, contentDescription = "Aleatorio", tint = if (shuffle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onPrevious, modifier = Modifier.size(54.dp)) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "Anterior", modifier = Modifier.size(34.dp))
            }
            Surface(
                onClick = onToggle,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(74.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = if (isPlaying) "Pausar" else "Reproducir", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(40.dp))
                }
            }
            IconButton(onClick = onNext, modifier = Modifier.size(54.dp)) {
                Icon(Icons.Default.SkipNext, contentDescription = "Siguiente", modifier = Modifier.size(34.dp))
            }
            IconButton(onClick = onRepeat) {
                Icon(
                    if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                    contentDescription = "Repetición",
                    tint = if (repeatMode != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ArtworkImage(
    filePath: String?,
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(filePath) {
        filePath?.let { path -> runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull() }
    }
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = "Carátula", modifier = modifier, contentScale = ContentScale.Crop)
    } else {
        Box(modifier, contentAlignment = Alignment.Center) {
            Icon(fallbackIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun TrackRow(
    track: Track,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    removeLabel: String = "Eliminar de la biblioteca",
    onChooseArtwork: (Track) -> Unit,
    artworkPath: (String?) -> String? = { null }
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).clickable(onClick = onClick).padding(horizontal = 5.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            ArtworkImage(filePath = artworkPath(track.artworkFileName), fallbackIcon = Icons.Default.MusicNote, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(track.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${track.artist} · ${formatTime(track.durationMs)}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = "Opciones de ${track.title}")
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                DropdownMenuItem(
                    text = { Text("Cambiar imagen") },
                    onClick = { menuExpanded = false; onChooseArtwork(track) }
                )
                DropdownMenuItem(
                    text = { Text("Reproducir") },
                    leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
                    onClick = { menuExpanded = false; onClick() }
                )
                DropdownMenuItem(
                    text = { Text(removeLabel) },
                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                    onClick = { menuExpanded = false; onRemove() }
                )
            }
        }
    }
}

@Composable
private fun SimpleTrackCard(track: Track, artworkPath: (String?) -> String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            ArtworkImage(filePath = artworkPath(track.artworkFileName), fallbackIcon = Icons.Default.MusicNote, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Text(formatTime(track.durationMs), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun EmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 42.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.size(76.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
        }
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun NameDialog(
    title: String,
    initialValue: String = "",
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(title, initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text("Nombre") }
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun AddTracksDialog(
    tracks: List<Track>,
    onDismiss: () -> Unit,
    onConfirm: (List<Track>) -> Unit
) {
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var searchQuery by remember { mutableStateOf("") }
    val filteredTracks = tracks.filter { track ->
        searchQuery.isBlank() || track.title.contains(searchQuery, ignoreCase = true) ||
            track.artist.contains(searchQuery, ignoreCase = true) ||
            track.album.contains(searchQuery, ignoreCase = true)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Añadir desde la biblioteca") },
        text = {
            if (tracks.isEmpty()) {
                Text("No hay canciones disponibles. Importa música en Biblioteca o comprueba que no estén ya en esta playlist.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Buscar canciones") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }
                    )
                    if (filteredTracks.isEmpty()) {
                        Text("No hay canciones que coincidan con la búsqueda.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        LazyColumn(Modifier.heightIn(max = 380.dp)) {
                            items(filteredTracks, key = { it.id }) { track ->
                                Row(Modifier.fillMaxWidth().clickable {
                                    selectedIds = if (track.id in selectedIds) selectedIds - track.id else selectedIds + track.id
                                }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = track.id in selectedIds, onCheckedChange = { checked ->
                                        selectedIds = if (checked) selectedIds + track.id else selectedIds - track.id
                                    })
                                    Spacer(Modifier.width(6.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(track.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(tracks.filter { it.id in selectedIds }) }, enabled = selectedIds.isNotEmpty()) {
                Text("Añadir (${selectedIds.size})")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun MonojoTheme(
    themeMode: String,
    accentName: String,
    content: @Composable () -> Unit
) {
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }
    val accent = accentColor(accentName)
    val onAccent = if (accent == Color(0xFFF7D819)) Color(0xFF171500) else Color.White
    val scheme = if (dark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.22f),
            onPrimaryContainer = Color(0xFFF7F2FF),
            background = Color(0xFF0D0D14),
            surface = Color(0xFF15151F),
            surfaceVariant = Color(0xFF20202B),
            onSurface = Color(0xFFF4F2FA),
            onSurfaceVariant = Color(0xFFB5B1C2)
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.15f),
            onPrimaryContainer = Color(0xFF211A30),
            background = Color(0xFFF8F7FC),
            surface = Color.White,
            surfaceVariant = Color(0xFFEDEBF4),
            onSurface = Color(0xFF1E1B24),
            onSurfaceVariant = Color(0xFF625D6B)
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

private fun accentColor(name: String): Color = when (name) {
    "yellow" -> Color(0xFFF7D819)
    "blue" -> Color(0xFF4F8DFF)
    "green" -> Color(0xFF24A879)
    "orange" -> Color(0xFFDF8B38)
    "pink" -> Color(0xFFE06B9B)
    else -> Color(0xFF9A7BFF)
}

private fun formatTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
    }
}
