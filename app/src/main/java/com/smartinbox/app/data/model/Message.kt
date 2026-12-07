package com.smartinbox.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MessageCategory {
    PERSONAL,
    TRANSACTION,
    PROMOTION,
    OTP,
    SPAM,
    UNKNOWN
}

@Entity(tableName = "messages")
data class Message(
    @PrimaryKey val id: Long,
    val threadId: Long,
    val address: String,
    val body: String,
    val date: Long,
    val type: Int, // 1 = inbox, 2 = sent
    val read: Boolean,
    val category: MessageCategory = MessageCategory.UNKNOWN,
    val isStarred: Boolean = false
)

data class Conversation(
    val threadId: Long,
    val address: String,
    val snippet: String,
    val date: Long,
    val unreadCount: Int,
    val category: MessageCategory
)
