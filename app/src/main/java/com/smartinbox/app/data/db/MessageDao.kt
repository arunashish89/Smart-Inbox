package com.smartinbox.app.data.db

import androidx.room.*
import com.smartinbox.app.data.model.Message
import com.smartinbox.app.data.model.MessageCategory
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages ORDER BY date DESC")
    fun getAllMessages(): Flow<List<Message>>

    @Query("SELECT * FROM messages WHERE category = :category ORDER BY date DESC")
    fun getMessagesByCategory(category: MessageCategory): Flow<List<Message>>

    @Query("SELECT * FROM messages WHERE threadId = :threadId ORDER BY date ASC")
    fun getMessagesByThread(threadId: Long): Flow<List<Message>>

    @Query("SELECT * FROM messages WHERE body LIKE '%' || :query || '%' OR address LIKE '%' || :query || '%' ORDER BY date DESC")
    fun searchMessages(query: String): Flow<List<Message>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(messages: List<Message>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: Message)

    @Update
    suspend fun update(message: Message)

    @Query("UPDATE messages SET category = :category WHERE id = :id")
    suspend fun updateCategory(id: Long, category: MessageCategory)

    @Query("DELETE FROM messages")
    suspend fun clearAll()
}
