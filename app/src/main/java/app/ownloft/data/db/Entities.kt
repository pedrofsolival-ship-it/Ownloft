package app.ownloft.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Modo de repeticao guardado por playlist (valores iguais aos do Player do Media3). */
object RepeatModes {
    const val OFF = 0
    const val ONE = 1
    const val ALL = 2
}

/** Ordenacao de uma playlist. */
object PlaylistSort {
    const val MANUAL = 0
    const val TITLE = 1
    const val ARTIST = 2
    const val DATE_ADDED = 3
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    /** Caminho de uma imagem copiada para o armazenamento privado da app (capa e fundo). */
    val coverPath: String? = null,
    val shuffle: Boolean = false,
    val repeatMode: Int = RepeatModes.OFF,
    val sortOrder: Int = PlaylistSort.MANUAL,
    /** Musica que toca primeiro ao reproduzir a playlist (null = a primeira da lista). */
    val startSongId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "playlist_songs",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["playlistId", "songId"], unique = true)],
)
data class PlaylistSongEntity(
    @PrimaryKey(autoGenerate = true) val entryId: Long = 0,
    val playlistId: Long,
    val songId: Long,
    val position: Int,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val songId: Long,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "play_events", indices = [Index("songId"), Index("playedAt")])
data class PlayEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val songId: Long,
    val playedAt: Long = System.currentTimeMillis(),
)

/** Resultado agregado para "mais ouvidas". */
data class SongPlayCount(val songId: Long, val plays: Int)

/** Resumo de playlist para listas. */
data class PlaylistSummary(
    val id: Long,
    val name: String,
    val description: String,
    val coverPath: String?,
    val songCount: Int,
    val updatedAt: Long = 0,
)
