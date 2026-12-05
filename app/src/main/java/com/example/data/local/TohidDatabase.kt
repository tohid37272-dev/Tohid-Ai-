package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val modelId: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["conversationId", "orderIndex"])]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val isFromUser: Boolean,
    val text: String,
    val timestampLabel: String,
    val createdAt: Long,
    val orderIndex: Int,
    val badge: String? = null,
    val isError: Boolean = false,
    val failedPrompt: String? = null
)

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY orderIndex ASC, createdAt ASC")
    fun observeMessages(conversationId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY orderIndex ASC, createdAt ASC")
    suspend fun getMessagesSnapshot(conversationId: String): List<MessageEntity>

    @Query("SELECT * FROM conversations WHERE id = :conversationId LIMIT 1")
    suspend fun getConversationById(conversationId: String): ConversationEntity?

    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getMostRecentConversation(): ConversationEntity?

    @Query("SELECT MAX(orderIndex) FROM messages WHERE conversationId = :conversationId")
    suspend fun getMaxOrderIndex(conversationId: String): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(conversation: ConversationEntity)

    @Query("UPDATE conversations SET title = :title, updatedAt = :updatedAt WHERE id = :conversationId")
    suspend fun updateConversationTitleAndTime(conversationId: String, title: String, updatedAt: Long)

    @Query("UPDATE conversations SET modelId = :modelId, updatedAt = :updatedAt WHERE id = :conversationId")
    suspend fun updateConversationModelAndTime(conversationId: String, modelId: String, updatedAt: Long)

    @Query("UPDATE conversations SET updatedAt = :updatedAt WHERE id = :conversationId")
    suspend fun updateConversationTime(conversationId: String, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Query("UPDATE messages SET text = :text, badge = :badge, isError = :isError, failedPrompt = :failedPrompt WHERE id = :messageId")
    suspend fun updateMessageState(
        messageId: String,
        text: String,
        badge: String?,
        isError: Boolean,
        failedPrompt: String?
    )

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesForConversation(conversationId: String)

    @Query("DELETE FROM conversations WHERE id = :conversationId")
    suspend fun deleteConversationById(conversationId: String)
}

@Database(
    entities = [ConversationEntity::class, MessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TohidDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao

    companion object {
        @Volatile
        private var INSTANCE: TohidDatabase? = null

        @Volatile
        private var instanceAppContext: Context? = null

        fun getInstance(context: Context): TohidDatabase {
            val appContext = context.applicationContext ?: context
            val current = INSTANCE
            if (current != null && instanceAppContext === appContext) {
                return current
            }
            return synchronized(this) {
                val existing = INSTANCE
                if (existing != null && instanceAppContext === appContext) {
                    existing
                } else {
                    val created = Room.databaseBuilder(
                        appContext,
                        TohidDatabase::class.java,
                        "tohid_ai.db"
                    ).build()
                    INSTANCE = created
                    instanceAppContext = appContext
                    created
                }
            }
        }

        fun createInMemory(context: Context): TohidDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext ?: context,
                TohidDatabase::class.java
            ).allowMainThreadQueries().build()
        }
    }
}
