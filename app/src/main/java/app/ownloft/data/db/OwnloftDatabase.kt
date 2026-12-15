package app.ownloft.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PlaylistEntity::class, PlaylistSongEntity::class, FavoriteEntity::class, PlayEventEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class OwnloftDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun playEventDao(): PlayEventDao

    companion object {
        fun create(context: Context): OwnloftDatabase =
            Room.databaseBuilder(context, OwnloftDatabase::class.java, "ownloft.db").build()
    }
}
