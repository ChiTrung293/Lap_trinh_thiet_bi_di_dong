package com.example.uth_todo

import com.example.uth_todo.data.api.TaskApiService
import com.example.uth_todo.data.model.Subtask
import com.example.uth_todo.data.model.Task
import org.junit.Assert.*
import org.junit.Test

class Tuan04TaskLogicTest {

    private val apiService = TaskApiService()

    @Test
    fun testFallbackTasksCount() {
        val tasks = apiService.fallbackTasks
        assertEquals("Phải có đủ 6 công việc mẫu", 6, tasks.size)
    }

    @Test
    fun testTodayTasksFiltering() {
        val tasks = apiService.fallbackTasks
        val selectedDate = "2026-10-20"

        val todayTasks = tasks.filter { it.date == selectedDate }
        assertEquals("Số việc hôm nay 20/10 phải là 4", 4, todayTasks.size)

        val taskIds = todayTasks.map { it.id }.toSet()
        assertTrue("Chứa task 4", taskIds.contains(4))
        assertTrue("Chứa task 1", taskIds.contains(1))
        assertTrue("Chứa task 2", taskIds.contains(2))
        assertTrue("Chứa task 3", taskIds.contains(3))
    }

    @Test
    fun testTodayProgressCalculation() {
        val tasks = apiService.fallbackTasks
        val selectedDate = "2026-10-20"
        val todayTasks = tasks.filter { it.date == selectedDate }

        val totalToday = todayTasks.size
        val completedToday = todayTasks.count { it.done }
        val percent = if (totalToday > 0) (completedToday * 100) / totalToday else 0

        assertEquals("Tổng số việc hôm nay là 4", 4, totalToday)
        assertEquals("Số việc hôm nay hoàn thành là 2 (id 4, 1)", 2, completedToday)
        assertEquals("Tiến độ là 50%", 50, percent)
    }

    @Test
    fun testCategoryRemainingCount() {
        val tasks = apiService.fallbackTasks

        // Học tập chưa hoàn thành (category == study && !done): id 2 và id 5
        val remainingStudy = tasks.count { it.isStudy && !it.done }
        assertEquals("Số việc Học tập còn lại là 2 (id 2, 5)", 2, remainingStudy)

        // Cuộc sống chưa hoàn thành (category == life && !done): id 3 và id 6
        val remainingLife = tasks.count { it.isLife && !it.done }
        assertEquals("Số việc Cuộc sống còn lại là 2 (id 3, 6)", 2, remainingLife)
    }

    @Test
    fun testToggleTaskDoneReactiveUpdate() {
        var tasks: List<Task> = apiService.fallbackTasks.toList()
        val selectedDate = "2026-10-20"

        // Ban đầu: 2/4 việc, 50%, remainingStudy = 2
        var todayTasks = tasks.filter { it.date == selectedDate }
        assertEquals(2, todayTasks.count { it.done })
        assertEquals(2, tasks.count { it.isStudy && !it.done })

        // Toggle task id 2 (Ôn chương 3 - study, 20/10) thành done = true
        tasks = tasks.map { if (it.id == 2) it.copy(done = !it.done) else it }
        todayTasks = tasks.filter { it.date == selectedDate }

        val completedTodayAfter = todayTasks.count { it.done }
        val percentAfter = (completedTodayAfter * 100) / todayTasks.size
        val remainingStudyAfter = tasks.count { it.isStudy && !it.done }

        assertEquals("Sau khi tích việc id 2, đã xong 3 việc hôm nay", 3, completedTodayAfter)
        assertEquals("Tiến độ hôm nay tăng lên 75%", 75, percentAfter)
        assertEquals("Học tập còn lại giảm xuống 1", 1, remainingStudyAfter)
    }

    @Test
    fun testMotivationalQuotes() {
        fun getQuote(percent: Int): String = when {
            percent == 0 -> "Bắt đầu ngày mới năng suất nhé!"
            percent in 1..49 -> "Khởi đầu tốt đẹp, tiếp tục nhé!"
            percent in 50..99 -> "Đã hơn nửa chặng, cố lên!"
            else -> "Xuất sắc! Bạn đã hoàn thành mọi việc!"
        }

        assertEquals("Bắt đầu ngày mới năng suất nhé!", getQuote(0))
        assertEquals("Khởi đầu tốt đẹp, tiếp tục nhé!", getQuote(25))
        assertEquals("Đã hơn nửa chặng, cố lên!", getQuote(50))
        assertEquals("Đã hơn nửa chặng, cố lên!", getQuote(75))
        assertEquals("Xuất sắc! Bạn đã hoàn thành mọi việc!", getQuote(100))
    }

    @Test
    fun testSubtaskModel() {
        val subtask = Subtask(title = "Làm bài tập", done = false)
        assertEquals("Làm bài tập", subtask.title)
        assertFalse(subtask.done)

        val updated = subtask.copyWith(done = true)
        assertTrue(updated.done)
        assertEquals("Làm bài tập", updated.title)
    }

    @Test
    fun testTaskModelCopyWith() {
        val task = Task(
            id = 10,
            title = "Test Task",
            category = "study",
            date = "2026-10-20",
            time = "10:00",
            done = false
        )
        assertTrue(task.isStudy)
        assertFalse(task.isLife)
        assertEquals("Học tập", task.displayCategory)

        val completedTask = task.copyWith(done = true)
        assertTrue(completedTask.done)
        assertEquals(task.id, completedTask.id)
    }
}
