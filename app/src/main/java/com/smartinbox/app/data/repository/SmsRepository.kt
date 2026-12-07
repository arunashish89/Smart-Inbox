package com.smartinbox.app.data.repository

import android.content.Context
import android.provider.Telephony
import com.smartinbox.app.data.db.MessageDao
import com.smartinbox.app.data.model.Message
import com.smartinbox.app.data.model.MessageCategory
import com.smartinbox.app.domain.MessageClassifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SmsRepository(
    private val context: Context,
    private val messageDao: MessageDao
) {
    fun getMessagesByCategory(category: MessageCategory): Flow<List<Message>> {
        return messageDao.getMessagesByCategory(category)
    }

    fun getAllMessages(): Flow<List<Message>> = messageDao.getAllMessages()

    fun search(query: String): Flow<List<Message>> = messageDao.searchMessages(query)

    suspend fun syncFromSystem() = withContext(Dispatchers.IO) {
        val messages = mutableListOf<Message>()
        val cursor = context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            arrayOf(
                Telephony.Sms._ID,
                Telephony.Sms.THREAD_ID,
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
                Telephony.Sms.TYPE,
                Telephony.Sms.READ
            ),
            null,
            null,
            Telephony.Sms.DEFAULT_SORT_ORDER
        )

        cursor?.use {
            val idIdx = it.getColumnIndex(Telephony.Sms._ID)
            val threadIdx = it.getColumnIndex(Telephony.Sms.THREAD_ID)
            val addressIdx = it.getColumnIndex(Telephony.Sms.ADDRESS)
            val bodyIdx = it.getColumnIndex(Telephony.Sms.BODY)
            val dateIdx = it.getColumnIndex(Telephony.Sms.DATE)
            val typeIdx = it.getColumnIndex(Telephony.Sms.TYPE)
            val readIdx = it.getColumnIndex(Telephony.Sms.READ)

            while (it.moveToNext()) {
                val id = it.getLong(idIdx)
                val address = it.getString(addressIdx) ?: "Unknown"
                val body = it.getString(bodyIdx) ?: ""
                val category = MessageClassifier.classify(address, body)

                messages.add(
                    Message(
                        id = id,
                        threadId = it.getLong(threadIdx),
                        address = address,
                        body = body,
                        date = it.getLong(dateIdx),
                        type = it.getInt(typeIdx),
                        read = it.getInt(readIdx) == 1,
                        category = category
                    )
                )
            }
        }

        if (messages.isNotEmpty()) {
            messageDao.insertAll(messages)
        }
    }
}
