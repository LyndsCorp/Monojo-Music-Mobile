package com.lyndscorp.monojomusic.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.lyndscorp.monojomusic.model.Playlist
import com.lyndscorp.monojomusic.model.Track

class MusicDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE songs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                artist TEXT NOT NULL,
                album TEXT NOT NULL,
                duration_ms INTEGER NOT NULL DEFAULT 0,
                file_name TEXT NOT NULL UNIQUE,
                mime_type TEXT NOT NULL,
                file_size INTEGER NOT NULL DEFAULT 0,
                date_added INTEGER NOT NULL,
                artwork_file_name TEXT
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE playlists (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                artwork_file_name TEXT
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE playlist_tracks (
                playlist_id INTEGER NOT NULL,
                track_id INTEGER NOT NULL,
                position INTEGER NOT NULL,
                PRIMARY KEY (playlist_id, track_id),
                FOREIGN KEY (playlist_id) REFERENCES playlists(id) ON DELETE CASCADE,
                FOREIGN KEY (track_id) REFERENCES songs(id) ON DELETE CASCADE
            )""".trimIndent()
        )
        db.execSQL("CREATE INDEX idx_playlist_tracks_order ON playlist_tracks(playlist_id, position)")
        db.execSQL("CREATE INDEX idx_songs_title ON songs(title COLLATE NOCASE)")
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE songs ADD COLUMN artwork_file_name TEXT")
            db.execSQL("ALTER TABLE playlists ADD COLUMN artwork_file_name TEXT")
        }
    }

    fun insertTrack(
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        fileName: String,
        mimeType: String,
        fileSize: Long,
        artworkFileName: String? = null
    ): Long {
        val values = ContentValues().apply {
            put("title", title)
            put("artist", artist)
            put("album", album)
            put("duration_ms", durationMs)
            put("file_name", fileName)
            put("mime_type", mimeType)
            put("file_size", fileSize)
            put("date_added", System.currentTimeMillis())
            put("artwork_file_name", artworkFileName)
        }
        return writableDatabase.insertOrThrow("songs", null, values)
    }

    fun getTracks(): List<Track> {
        val result = mutableListOf<Track>()
        readableDatabase.query(
            "songs",
            arrayOf("id", "title", "artist", "album", "duration_ms", "file_name", "mime_type", "file_size", "date_added", "artwork_file_name"),
            null,
            null,
            null,
            null,
            "date_added DESC, title COLLATE NOCASE ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += Track(
                    id = cursor.getLong(0),
                    title = cursor.getString(1),
                    artist = cursor.getString(2),
                    album = cursor.getString(3),
                    durationMs = cursor.getLong(4),
                    fileName = cursor.getString(5),
                    mimeType = cursor.getString(6),
                    fileSize = cursor.getLong(7),
                    dateAdded = cursor.getLong(8),
                    artworkFileName = cursor.getString(9)
                )
            }
        }
        return result
    }

    fun deleteTrack(trackId: Long) {
        writableDatabase.delete("playlist_tracks", "track_id = ?", arrayOf(trackId.toString()))
        writableDatabase.delete("songs", "id = ?", arrayOf(trackId.toString()))
    }

    fun setTrackArtwork(trackId: Long, fileName: String?) {
        val values = ContentValues().apply { put("artwork_file_name", fileName) }
        writableDatabase.update("songs", values, "id = ?", arrayOf(trackId.toString()))
    }

    fun setPlaylistArtwork(playlistId: Long, fileName: String?) {
        val values = ContentValues().apply { put("artwork_file_name", fileName) }
        writableDatabase.update("playlists", values, "id = ?", arrayOf(playlistId.toString()))
    }

    fun createPlaylist(name: String): Long {
        val values = ContentValues().apply {
            put("name", name.trim())
            put("created_at", System.currentTimeMillis())
        }
        return writableDatabase.insertOrThrow("playlists", null, values)
    }

    fun getPlaylists(): List<Playlist> {
        val result = mutableListOf<Playlist>()
        readableDatabase.rawQuery(
            """SELECT p.id, p.name, COUNT(pt.track_id), p.artwork_file_name
               FROM playlists p LEFT JOIN playlist_tracks pt ON pt.playlist_id = p.id
               GROUP BY p.id, p.name, p.artwork_file_name ORDER BY p.created_at DESC""".trimIndent(),
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += Playlist(cursor.getLong(0), cursor.getString(1), cursor.getInt(2), cursor.getString(3))
            }
        }
        return result
    }

    fun getPlaylistTracks(playlistId: Long): List<Track> {
        val result = mutableListOf<Track>()
        readableDatabase.rawQuery(
            """SELECT s.id, s.title, s.artist, s.album, s.duration_ms,
                      s.file_name, s.mime_type, s.file_size, s.date_added, s.artwork_file_name
               FROM playlist_tracks pt
               INNER JOIN songs s ON s.id = pt.track_id
               WHERE pt.playlist_id = ?
               ORDER BY pt.position ASC""".trimIndent(),
            arrayOf(playlistId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += Track(
                    id = cursor.getLong(0),
                    title = cursor.getString(1),
                    artist = cursor.getString(2),
                    album = cursor.getString(3),
                    durationMs = cursor.getLong(4),
                    fileName = cursor.getString(5),
                    mimeType = cursor.getString(6),
                    fileSize = cursor.getLong(7),
                    dateAdded = cursor.getLong(8),
                    artworkFileName = cursor.getString(9)
                )
            }
        }
        return result
    }

    fun addTracksToPlaylist(playlistId: Long, trackIds: List<Long>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            var position = 0
            db.rawQuery(
                "SELECT COALESCE(MAX(position) + 1, 0) FROM playlist_tracks WHERE playlist_id = ?",
                arrayOf(playlistId.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) position = cursor.getInt(0)
            }
            trackIds.distinct().forEach { trackId ->
                val values = ContentValues().apply {
                    put("playlist_id", playlistId)
                    put("track_id", trackId)
                    put("position", position++)
                }
                db.insertWithOnConflict("playlist_tracks", null, values, SQLiteDatabase.CONFLICT_IGNORE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        writableDatabase.delete(
            "playlist_tracks",
            "playlist_id = ? AND track_id = ?",
            arrayOf(playlistId.toString(), trackId.toString())
        )
    }

    fun renamePlaylist(playlistId: Long, name: String) {
        val values = ContentValues().apply { put("name", name.trim()) }
        writableDatabase.update("playlists", values, "id = ?", arrayOf(playlistId.toString()))
    }

    fun deletePlaylist(playlistId: Long) {
        writableDatabase.delete("playlist_tracks", "playlist_id = ?", arrayOf(playlistId.toString()))
        writableDatabase.delete("playlists", "id = ?", arrayOf(playlistId.toString()))
    }

    companion object {
        private const val DATABASE_NAME = "monojo_music.db"
        private const val DATABASE_VERSION = 2
    }
}
