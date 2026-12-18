package com.sakina.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "entries")
data class Entry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val time: Long,
    val sources: String,
    val intensity: Int,
    val helped: String,
    val place: String
)

@Dao
interface EntryDao {
    @Query("SELECT * FROM entries ORDER BY time DESC")
    fun all(): Flow<List<Entry>>

    @Insert
    suspend fun insert(entry: Entry)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM entries")
    suspend fun clear()
}

@Database(entities = [Entry::class], version = 1, exportSchema = false)
abstract class Db : RoomDatabase() {
    abstract fun dao(): EntryDao

    companion object {
        @Volatile
        private var instance: Db? = null

        fun get(ctx: Context): Db = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(ctx.applicationContext, Db::class.java, "sakina.db")
                .build()
                .also { instance = it }
        }
    }
}
