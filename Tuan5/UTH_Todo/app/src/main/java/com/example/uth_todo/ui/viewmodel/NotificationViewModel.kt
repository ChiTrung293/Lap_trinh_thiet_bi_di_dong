package com.example.uth_todo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.uth_todo.data.model.NotificationItem
import com.example.uth_todo.data.model.NotificationType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel quản lý chức năng Thông báo theo kiến trúc MVVM (Thực hành 1):
 * - Khởi tạo danh sách thông báo trong ViewModel.
 * - Sau 10 giây tự động đưa danh sách về rỗng để màn hình chuyển sang giao diện emptyView.
 */
class NotificationViewModel(
    initialNotifications: List<NotificationItem> = createSampleNotifications(),
    private val autoClearDelayMs: Long = AUTO_CLEAR_DELAY_MS,
    autoStartCountdown: Boolean = true,
    private val coroutineScopeOverride: CoroutineScope? = null
) : ViewModel() {

    companion object {
        const val AUTO_CLEAR_DELAY_MS = 10_000L

        fun createSampleNotifications(): List<NotificationItem> = listOf(
            NotificationItem(
                id = "notif_upcoming_1",
                title = "Sắp đến hạn",
                body = "Ôn chương 3 – Cấu trúc dữ liệu lúc 14:00.",
                timeLabel = "13:45",
                type = NotificationType.UPCOMING.name,
                isRead = false
            ),
            NotificationItem(
                id = "notif_overdue_2",
                title = "Đã quá hạn",
                body = "Bài đọc tham khảo môn Mạng máy tính chưa xong.",
                timeLabel = "10:10",
                type = NotificationType.OVERDUE.name,
                isRead = false
            ),
            NotificationItem(
                id = "notif_success_3",
                title = "Làm tốt lắm!",
                body = "Bạn đã xong 2 việc trong sáng nay.",
                timeLabel = "11:30",
                type = NotificationType.SUCCESS.name,
                isRead = true
            ),
            NotificationItem(
                id = "notif_reminder_4",
                title = "Nhắc việc",
                body = "Họp nhóm đồ án trong tuần này.",
                timeLabel = "Hôm qua",
                type = NotificationType.REMINDER.name,
                isRead = true
            )
        )
    }

    private val scope: CoroutineScope = coroutineScopeOverride ?: viewModelScope

    private val _notifications = MutableStateFlow(initialNotifications)
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val isEmpty: StateFlow<Boolean> = _notifications
        .map { it.isEmpty() }
        .stateIn(scope, SharingStarted.Eagerly, initialNotifications.isEmpty())

    val hasUnread: StateFlow<Boolean> = _notifications
        .map { list -> list.any { !it.isRead } }
        .stateIn(scope, SharingStarted.Eagerly, initialNotifications.any { !it.isRead })

    private var autoClearJob: Job? = null

    init {
        if (autoStartCountdown) {
            startAutoClearCountdown()
        }
    }

    /**
     * Bắt đầu đếm ngược 10 giây; sau 10 giây cho danh sách về rỗng để UI hiển thị emptyView.
     */
    fun startAutoClearCountdown(forceRestart: Boolean = false) {
        if (_notifications.value.isEmpty()) return
        if (!forceRestart && autoClearJob?.isActive == true) return

        autoClearJob?.cancel()
        autoClearJob = scope.launch {
            delay(autoClearDelayMs)
            _notifications.value = emptyList()
        }
    }

    fun markAllAsRead() {
        if (_notifications.value.none { !it.isRead }) return
        _notifications.value = _notifications.value.map { it.copy(isRead = true) }
    }

    fun markAsRead(notificationId: String) {
        _notifications.value = _notifications.value.map { item ->
            if (item.id == notificationId && !item.isRead) {
                item.copy(isRead = true)
            } else {
                item
            }
        }
    }

    fun clearNotifications() {
        autoClearJob?.cancel()
        _notifications.value = emptyList()
    }

    fun reloadSampleNotifications() {
        _isRefreshing.value = true
        _notifications.value = createSampleNotifications()
        _isRefreshing.value = false
        startAutoClearCountdown(forceRestart = true)
    }

    override fun onCleared() {
        autoClearJob?.cancel()
        super.onCleared()
    }
}

