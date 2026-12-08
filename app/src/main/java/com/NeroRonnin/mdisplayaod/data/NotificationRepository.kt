package com.NeroRonnin.mdisplayaod.data

import com.NeroRonnin.mdisplayaod.model.NotificationItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object NotificationRepository {

    private val _notifications =
        MutableStateFlow<List<NotificationItem>>(emptyList())

    val notifications: StateFlow<List<NotificationItem>> =
        _notifications.asStateFlow()

    fun addOrUpdate(notification: NotificationItem) {
        _notifications.update { current ->
            (current.filterNot { it.id == notification.id } + notification)
                .sortedByDescending { it.timestamp }
                .take(5)
        }
    }

    fun remove(id: String) {
        _notifications.update { current ->
            current.filterNot { it.id == id }
        }
    }

    fun clear() {
        _notifications.value = emptyList()
    }
}