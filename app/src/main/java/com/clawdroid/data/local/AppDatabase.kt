package com.clawdroid.data.local
import android.content.Context
import androidx.room.*

@Database(entities = [MessageEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    companion object { fun build(ctx: Context) = Room.databaseBuilder(ctx, AppDatabase::class.java, "clawdroid.db").fallbackToDestructiveMigration().build() }
}

@Entity(tableName = "messages")
data class MessageEntity(@PrimaryKey val id: String, @ColumnInfo(name = "session_id") val sessionId: String, @ColumnInfo(name = "role") val role: String, @ColumnInfo(name = "content") val content: String, @ColumnInfo(name = "timestamp") val timestamp: Long)

@Dao
interface SessionDao {
    @Query("SELECT * FROM messages WHERE session_id = :sid ORDER BY timestamp ASC") suspend fun getMessages(sid: String): List<MessageEntity>
    @Query("SELECT * FROM messages WHERE session_id = :sid ORDER BY timestamp DESC LIMIT :lim") suspend fun getRecentMessages(sid: String, lim: Int): List<MessageEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertMessage(msg: MessageEntity)
    @Query("DELETE FROM messages WHERE session_id = :sid") suspend fun clearSession(sid: String)
    @Query("SELECT DISTINCT session_id FROM messages ORDER BY timestamp DESC") suspend fun getAllSessionIds(): List<String>
}