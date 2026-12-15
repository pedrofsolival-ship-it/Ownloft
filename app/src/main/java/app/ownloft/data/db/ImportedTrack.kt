package app.ownloft.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/**
 * Musica escolhida manualmente no armazenamento do telemovel (ficheiro ou pasta).
 * O ficheiro nunca e copiado nem alterado: guarda-se apenas o endereco (URI) e os metadados.
 */
@Entity(tableName = "imported_tracks", indices = [Index(value = ["uri"], unique = true)])
data class ImportedTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uri: String,
    val title: String,
    val artist: String? = null,
    val album: String? = null,
    val durationMs: Long = 0,
    val trackNumber: Int = 0,
    /** Caminho de apresentacao da pasta, por exemplo "Musica/Rock/". */
    val folder: String,
    val addedAt: Long = System.currentTimeMillis(),
)

@Dao
interface ImportedTrackDao {
    @Query("SELECT * FROM imported_tracks ORDER BY title COLLATE NOCASE")
    fun observeAll(): Flow<List<ImportedTrackEntity>>

    @Query("SELECT * FROM imported_tracks")
    suspend fun getAll(): List<ImportedTrackEntity>

    @Query("SELECT uri FROM imported_tracks")
    suspend fun allUris(): List<String>

    /** Devolve -1 para as linhas ignoradas por ja existirem. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(tracks: List<ImportedTrackEntity>): List<Long>

    @Query("DELETE FROM imported_tracks WHERE id = :id")
    suspend fun delete(id: Long)
}

/**
 * Base de dados propria para as musicas importadas, separada da base das playlists:
 * assim o esquema das playlists, favoritos e historico fica intacto.
 */
@Database(entities = [ImportedTrackEntity::class], version = 1, exportSchema = false)
abstract class ImportsDatabase : RoomDatabase() {
    abstract fun importedTrackDao(): ImportedTrackDao

    companion object {
        fun create(context: Context): ImportsDatabase =
            Room.databaseBuilder(context, ImportsDatabase::class.java, "ownloft_imports.db").build()
    }
}
