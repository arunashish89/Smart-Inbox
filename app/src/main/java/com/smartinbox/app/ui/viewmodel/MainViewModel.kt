package com.smartinbox.app.ui.viewmodel

import android.app.role.RoleManager
import android.content.Context
import android.os.Build
import android.provider.Telephony
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartinbox.app.data.db.MessageDao
import com.smartinbox.app.data.model.Message
import com.smartinbox.app.data.model.MessageCategory
import com.smartinbox.app.data.repository.SmsRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(
    private val messageDao: MessageDao,
    private val context: Context
) : ViewModel() {

    private val repository = SmsRepository(context, messageDao)

    private val _selectedCategory = MutableStateFlow<MessageCategory?>(null)
    val selectedCategory: StateFlow<MessageCategory?> = _selectedCategory.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isDefaultSmsApp = MutableStateFlow(false)
    val isDefaultSmsApp: StateFlow<Boolean> = _isDefaultSmsApp.asStateFlow()

    val messages: StateFlow<List<Message>> = _selectedCategory
        .flatMapLatest { category ->
            if (category == null) {
                repository.getAllMessages()
            } else {
                repository.getMessagesByCategory(category)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun selectCategory(category: MessageCategory?) {
        _selectedCategory.value = category
    }

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                repository.syncFromSystem()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun checkDefaultSmsStatus() {
        _isDefaultSmsApp.value = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager.isRoleHeld(RoleManager.ROLE_SMS)
        } else {
            Telephony.Sms.getDefaultSmsPackage(context) == context.packageName
        }
    }

    class Factory(
        private val messageDao: MessageDao,
        private val context: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(messageDao, context) as T
        }
    }
}
