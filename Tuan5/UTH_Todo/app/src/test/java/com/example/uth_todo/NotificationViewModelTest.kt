package com.example.uth_todo

import com.example.uth_todo.data.model.NotificationItem
import com.example.uth_todo.data.model.NotificationType
import com.example.uth_todo.ui.viewmodel.NotificationViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationViewModelTest {

    @Test
    fun defaultDelayIsTenSecondsAndInitialListMatchesSlide51() {
        assertEquals(10_000L, NotificationViewModel.AUTO_CLEAR_DELAY_MS)

        val scope = CoroutineScope(Dispatchers.Unconfined)
        val vm = NotificationViewModel(
            autoStartCountdown = false,
            coroutineScopeOverride = scope
        )

        val list = vm.notifications.value
        assertEquals(4, list.size)
        assertFalse(vm.isEmpty.value)
        assertTrue(vm.hasUnread.value)

        assertEquals("Sắp đến hạn", list[0].title)
        assertEquals("13:45", list[0].timeLabel)
        assertEquals(NotificationType.UPCOMING, list[0].resolveType())
        assertFalse(list[0].isRead)

        assertEquals("Đã quá hạn", list[1].title)
        assertEquals("10:10", list[1].timeLabel)
        assertEquals(NotificationType.OVERDUE, list[1].resolveType())
        assertFalse(list[1].isRead)

        assertEquals("Làm tốt lắm!", list[2].title)
        assertEquals("11:30", list[2].timeLabel)
        assertEquals(NotificationType.SUCCESS, list[2].resolveType())
        assertTrue(list[2].isRead)

        assertEquals("Nhắc việc", list[3].title)
        assertEquals("Hôm qua", list[3].timeLabel)
        assertEquals(NotificationType.REMINDER, list[3].resolveType())
        assertTrue(list[3].isRead)
    }

    @Test
    fun markAsReadAndMarkAllAsReadUpdateUnreadState() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val vm = NotificationViewModel(
            autoStartCountdown = false,
            coroutineScopeOverride = scope
        )

        vm.markAsRead("notif_upcoming_1")
        assertTrue(vm.notifications.value[0].isRead)
        assertTrue(vm.hasUnread.value) // notif_overdue_2 vẫn chưa đọc

        vm.markAllAsRead()
        assertTrue(vm.notifications.value.all { it.isRead })
        assertFalse(vm.hasUnread.value)
    }

    @Test
    fun autoClearCountdownEmptiesNotificationsAfterConfiguredDelay() = runBlocking {
        val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val vm = NotificationViewModel(
                autoClearDelayMs = 80L,
                autoStartCountdown = true,
                coroutineScopeOverride = bgScope
            )

            assertEquals(4, vm.notifications.value.size)
            assertFalse(vm.isEmpty.value)

            // Chờ vượt qua thời gian đếm ngược để xác nhận danh sách tự về rỗng (emptyView)
            val deadline = System.currentTimeMillis() + 1_500L
            while (vm.notifications.value.isNotEmpty() && System.currentTimeMillis() < deadline) {
                delay(20L)
            }

            assertTrue(vm.notifications.value.isEmpty())
            assertTrue(vm.isEmpty.value)
            assertFalse(vm.hasUnread.value)
        } finally {
            bgScope.cancel()
        }
    }

    @Test
    fun unknownTypeSafelyFallsBackToReminder() {
        val custom = NotificationItem(
            id = "custom_1",
            title = "Thông báo",
            body = "Nội dung",
            type = "UNKNOWN_VALUE"
        )
        assertEquals(NotificationType.REMINDER, custom.resolveType())
    }
}

