package com.example.uth_todo

import com.example.uth_todo.data.api.TaskApiService
import com.example.uth_todo.data.model.Subtask
import com.example.uth_todo.data.model.Task
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit Test kiểm tra tính đúng đắn của cấu hình API và toàn bộ 4 phương thức HTTP:
 * 1. GET (fetchTasks / getTasks, getTaskById)
 * 2. POST (createTask / postTask)
 * 3. PUT (updateTask / putTask / updateTaskPut / updateTaskStatus)
 * 4. DELETE (deleteTask)
 */
class TaskApiServiceTest {

    private lateinit var apiService: TaskApiService

    @Before
    fun setUp() {
        apiService = TaskApiService()
    }

    @Test
    fun testConfiguredEndpointAndBearerToken() {
        assertEquals("https://share.tryapps.store/mock/teach/tasks", apiService.endpointUrl)
        assertEquals("TuanTruong-uth-student", apiService.authToken)
    }

    @Test
    fun testFallbackTasksContainsSixItems() {
        val fallback = apiService.fallbackTasks
        assertEquals(6, fallback.size)
        assertTrue(fallback.any { it.id == 4 && it.title.contains("thể dục") })
        assertTrue(fallback.any { it.id == 1 && it.title.contains("Lập trình di động") })
    }

    @Test
    fun testTaskModelJsonSerializationAndFallbackMerge() {
        val original = Task(
            id = 99,
            title = "Kiểm tra Unit Test",
            note = "Ghi chú mẫu",
            category = "study",
            date = "2026-10-20",
            time = "10:00",
            priority = "high",
            remind = true,
            done = false,
            subtasks = listOf(
                Subtask("Subtask 1", true),
                Subtask("Subtask 2", false)
            )
        )

        val json = original.toJson()
        val restored = Task.fromJson(json)

        assertEquals(original.id, restored.id)
        assertEquals(original.title, restored.title)
        assertEquals(original.category, restored.category)
        assertEquals(original.date, restored.date)
        assertEquals(original.time, restored.time)
        assertEquals(original.priority, restored.priority)
        assertEquals(original.remind, restored.remind)
        assertEquals(original.done, restored.done)
        assertEquals(2, restored.subtasks.size)
        assertEquals(1, restored.completedSubtasksCount)
        assertEquals(2, restored.totalSubtasksCount)

        // Kiểm tra trường hợp server chỉ trả về JSON một phần (ví dụ {"id": 105})
        val partialServerJson = JSONObject("""{"id": 105}""")
        val merged = Task.fromJson(partialServerJson, fallback = original.copy(id = 105))
        assertEquals(105, merged.id)
        assertEquals(original.title, merged.title)
        assertEquals(2, merged.subtasks.size)
    }

    @Test
    fun testOfflineFallbackCrudOperations() = runBlocking {
        // Sử dụng cổng nội bộ không mở để giả lập chế độ Offline nhanh không cần đợi mạng
        val offlineApi = TaskApiService(endpointUrl = "http://127.0.0.1:1/mock/teach/tasks")

        // 1. [GET Offline]
        val initialCount = offlineApi.fallbackTasks.size
        assertEquals(6, initialCount)

        // 2. [POST Offline Fallback]
        val newTask = Task(
            id = 0,
            title = "Task test thêm mới POST",
            category = "study",
            date = "2026-10-20",
            time = "11:00",
            priority = "high",
            remind = true,
            done = false,
            subtasks = listOf(Subtask("Bước 1", false))
        )
        offlineApi.postTask(newTask)
        assertTrue(offlineApi.fallbackTasks.any { it.title == "Task test thêm mới POST" })

        // 3. [PUT Offline Fallback]
        val taskToUpdate = offlineApi.fallbackTasks.first().copy(title = "Task đã sửa tiêu đề PUT")
        offlineApi.putTask(taskToUpdate.id, taskToUpdate)
        assertTrue(offlineApi.fallbackTasks.any { it.title == "Task đã sửa tiêu đề PUT" })

        // 4. [PUT / PATCH Status Update]
        val targetId = offlineApi.fallbackTasks.first().id
        offlineApi.updateTaskStatus(targetId, true)
        assertTrue(offlineApi.fallbackTasks.first { it.id == targetId }.done)

        // 5. [DELETE Offline Fallback]
        val idToDelete = offlineApi.fallbackTasks.last().id
        offlineApi.deleteTask(idToDelete)
        assertFalse(offlineApi.fallbackTasks.any { it.id == idToDelete })

        // 6. [Reset Fallback]
        offlineApi.resetFallbackTasks()
        assertEquals(6, offlineApi.fallbackTasks.size)
    }
}
