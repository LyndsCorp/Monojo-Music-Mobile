package com.lyndscorp.monojomusic.data

import android.content.ContentResolver
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.lyndscorp.monojomusic.model.Playlist
import com.lyndscorp.monojomusic.model.Track
import java.io.File
import java.util.UUID

class MusicRepository(context: Context) {
    private val appContext = context.applicationContext
    private val database = MusicDatabase(appContext)
    private val audioDirectory = File(appContext.filesDir, "audio").apply { mkdirs() }
    private val artworkDirectory = File(appContext.filesDir, "artwork").apply { mkdirs() }

    fun tracks(): List<Track> = database.getTracks()

    fun playlists(): List<Playlist> = database.getPlaylists()

    fun playlistTracks(playlistId: Long): List<Track> = database.getPlaylistTracks(playlistId)

    fun audioFile(track: Track): File = File(audioDirectory, track.fileName)

    fun importFiles(uris: List<Uri>): ImportResult {
        var imported = 0
        val failures = mutableListOf<String>()
        uris.forEach { uri ->
            var copiedFile: File? = null
            try {
                val displayName = queryDisplayName(appContext.contentResolver, uri)
                    ?: "audio-${System.currentTimeMillis()}"
                val extension = displayName.substringAfterLast('.', "audio")
                    .lowercase()
                    .filter { it.isLetterOrDigit() }
                    .take(8)
                    .ifBlank { "audio" }
                if (extension !in setOf("mp3", "m4a", "mp4", "aac", "flac", "wav", "ogg", "opus", "amr", "3gp", "wma")) {
                    throw IllegalArgumentException("«$displayName» no parece ser un archivo de audio compatible")
                }
                val fileName = "${UUID.randomUUID()}.$extension"
                val outputFile = File(audioDirectory, fileName)
                copiedFile = outputFile

                val source = appContext.contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("Android no pudo abrir el archivo")
                source.use { input ->
                    outputFile.outputStream().buffered().use { output -> input.copyTo(output) }
                }

                val metadata = readMetadata(outputFile, displayName)
                val artworkFileName = metadata.embeddedArtwork?.let { bytes ->
                    val artworkName = "embedded-${UUID.randomUUID()}.jpg"
                    File(artworkDirectory, artworkName).writeBytes(bytes)
                    artworkName
                }
                val mimeType = appContext.contentResolver.getType(uri)
                    ?: mimeFromExtension(extension)
                database.insertTrack(
                    title = metadata.title,
                    artist = metadata.artist,
                    album = metadata.album,
                    durationMs = metadata.durationMs,
                    fileName = fileName,
                    mimeType = mimeType,
                    fileSize = outputFile.length(),
                    artworkFileName = artworkFileName
                )
                imported++
            } catch (error: Exception) {
                copiedFile?.delete()
                failures += error.localizedMessage ?: "No se pudo importar un archivo"
            }
        }
        return ImportResult(imported, failures)
    }

    fun deleteTrack(track: Track) {
        database.deleteTrack(track.id)
        audioFile(track).delete()
        track.artworkFileName?.let { File(artworkDirectory, it).delete() }
    }

    fun artworkFile(fileName: String?): File? = fileName?.let { File(artworkDirectory, it) }

    fun importArtwork(uri: Uri): String {
        val name = "custom-${UUID.randomUUID()}"
        val extension = appContext.contentResolver.getType(uri)?.substringAfter('/')?.takeIf { it.matches(Regex("[A-Za-z0-9]+")) } ?: "img"
        val file = File(artworkDirectory, "$name.$extension")
        appContext.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "No se pudo abrir la imagen" }
            file.outputStream().use { output -> input.copyTo(output) }
        }
        return file.name
    }

    fun setTrackArtwork(trackId: Long, fileName: String?) = database.setTrackArtwork(trackId, fileName)
    fun setPlaylistArtwork(playlistId: Long, fileName: String?) = database.setPlaylistArtwork(playlistId, fileName)

    fun createPlaylist(name: String) = database.createPlaylist(name)

    fun addTracksToPlaylist(playlistId: Long, trackIds: List<Long>) =
        database.addTracksToPlaylist(playlistId, trackIds)

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) =
        database.removeTrackFromPlaylist(playlistId, trackId)

    fun renamePlaylist(playlistId: Long, name: String) = database.renamePlaylist(playlistId, name)

    fun deletePlaylist(playlistId: Long) = database.deletePlaylist(playlistId)

    private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun readMetadata(file: File, originalName: String): AudioMetadata {
        val fallbackTitle = originalName.substringBeforeLast('.', originalName)
            .ifBlank { "Sin título" }
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            AudioMetadata(
                title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() } ?: fallbackTitle,
                artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?.takeIf { it.isNotBlank() } ?: "Artista desconocido",
                album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                    ?.takeIf { it.isNotBlank() } ?: "Álbum desconocido",
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L,
                embeddedArtwork = retriever.embeddedPicture
            )
        } catch (_: Exception) {
            AudioMetadata(fallbackTitle, "Artista desconocido", "Álbum desconocido", 0L, null)
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun mimeFromExtension(extension: String): String = when (extension) {
        "mp3" -> "audio/mpeg"
        "m4a", "mp4" -> "audio/mp4"
        "aac" -> "audio/aac"
        "flac" -> "audio/flac"
        "wav" -> "audio/wav"
        "ogg", "opus" -> "audio/ogg"
        "amr" -> "audio/amr"
        else -> "application/octet-stream"
    }
}

data class ImportResult(val imported: Int, val failures: List<String>)

private data class AudioMetadata(
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val embeddedArtwork: ByteArray?
)
