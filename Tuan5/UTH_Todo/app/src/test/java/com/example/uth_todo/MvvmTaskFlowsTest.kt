package com.example.uth_todo

import com.example.uth_todo.data.api.TaskApiService
import com.example.uth_todo.data.model.Subtask
import com.example.uth_todo.data.model.Task
import com.example.uth_todo.data.repository.TaskRepository
import com.example.uth_todo.ui.viewmodel.AddEditTaskViewModel
import com.example.uth_todo.ui.viewmodel.HomeViewModel
import com.example.uth_todo.ui.viewmodel.TaskDetailViewModel
import com.example.uth_todo.ui.viewmodel.TaskListViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests kiểm tra toàn bộ 3 luồng MVVM mới (Add/Edit + Lịch, TaskList, TaskDetail)
 * và đồng bộ dữ liệu dùng chung qua TaskRepository.
 */
class MvvmTaskFlowsTest {

    private fun createOfflineRepository(): TaskRepository {
        val offlineApi = TaskApiService(
            endpointUrl = "http://127.0.0.1:1/mock/teach/tasks",
            ioDispatcher = Dispatchers.Unconfined
        )
        return TaskRepository(offlineApi)
    }

    @Test
    fun testRelativeDateFormatting() {
        val today = Task(date = "2026-10-20", time = "14:00")
        val tomorrow = Task(date = "2026-10-21", time = "21:00")
        val thisWeek = Task(date = "2026-10-25", time = "20:00")
        val custom = Task(date = "2026-11-05", time = "08:30")

        assertEquals("Thứ Ba, 20/10/2026", Task.formatVietnameseFullDate("2026-10-20"))
        assertEquals("Thứ Sáu, 20/11/2026", Task.formatVietnameseFullDate("2026-11-20"))
        assertEquals("Hôm nay, 14:00", today.formatRelativeDateTime())
        assertEquals("Ngày mai, 21:00", tomorrow.formatRelativeDateTime())
        assertEquals("Tuần này, 20:00", thisWeek.formatRelativeDateTime())
        assertEquals("Thứ Năm, 05/11, 08:30", custom.formatRelativeDateTime())
    }

    @Test
    fun testTaskListViewModelSectionsFilteringAndToggle() {
        val repo = createOfflineRepository()
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val listVm = TaskListViewModel(repo, scope)

        listVm.loadTasks()

        assertEquals(6, listVm.allTasks.value.size)
        assertEquals(4, listVm.incompleteTotalCount.value)
        assertEquals(4, listVm.todoTasks.value.size)
        assertEquals(2, listVm.doneTasks.value.size)

        // Lọc theo danh mục "Học tập"
        listVm.onCategorySelected("Học tập")
        assertEquals(2, listVm.todoTasks.value.size)
        assertEquals(1, listVm.doneTasks.value.size)

        // Lọc theo danh mục "Cuộc sống"
        listVm.onCategorySelected("Cuộc sống")
        assertEquals(2, listVm.todoTasks.value.size)
        assertEquals(1, listVm.doneTasks.value.size)

        // Tìm kiếm theo từ khóa
        listVm.onCategorySelected("Tất cả")
        listVm.onSearchQueryChange("đồ án")
        assertEquals(1, listVm.todoTasks.value.size)
        assertEquals(5, listVm.todoTasks.value.first().id)
        assertTrue(listVm.doneTasks.value.isEmpty())

        // Đặt lại bộ lọc và tick hoàn thành công việc id = 2
        listVm.onSearchQueryChange("")
        listVm.toggleTaskDone(2)
        assertEquals(3, listVm.incompleteTotalCount.value)
        assertEquals(3, listVm.todoTasks.value.size)
        assertEquals(3, listVm.doneTasks.value.size)
    }

    @Test
    fun testAddEditTaskViewModelCreateAndEditSyncedAcrossViewModels() {
        val repo = createOfflineRepository()
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val homeVm = HomeViewModel(repo, scope)
        val listVm = TaskListViewModel(repo, scope)
        val addEditVm = AddEditTaskViewModel(repo, scope)

        // Mặc định màn hình Việc mới mở lịch tại ngày hiện tại thực tế của thiết bị
        addEditVm.initForCreate()
        val defaultState = addEditVm.uiState.value
        assertFalse(defaultState.isEditMode)
        assertFalse(defaultState.canSave)
        assertEquals("study", defaultState.category)
        assertEquals(Task.todaySystemIsoDate(), defaultState.date)
        assertEquals("19:00", defaultState.time)
        assertTrue(defaultState.remind)
        assertEquals("medium", defaultState.priority)

        // Nhập dữ liệu công việc mới và chọn ngày qua Lịch
        addEditVm.onTitleChange("Ôn chương 4 – Giải thuật")
        addEditVm.onNoteChange("Xem lại cây nhị phân và đệ quy")
        addEditVm.onCategoryChange("life")
        addEditVm.onDateSelected("2026-11-25")
        addEditVm.onTimeChange("20:30")
        addEditVm.onPriorityChange("high")
        assertEquals("2026-11-25", addEditVm.uiState.value.date)
        assertTrue(addEditVm.uiState.value.canSave)

        var createdTask: Task? = null
        addEditVm.saveTask { createdTask = it }

        assertNotNull(createdTask)
        assertEquals("Ôn chương 4 – Giải thuật", createdTask!!.title)
        assertEquals("2026-11-25", createdTask!!.date)
        assertEquals(7, repo.tasks.value.size)
        assertEquals(5, listVm.incompleteTotalCount.value)
        assertEquals(3, homeVm.remainingLifeCount.value)

        // Chỉnh sửa công việc id = 2 (phải giữ nguyên 2 subtasks hiện có)
        val task2 = repo.tasks.value.first { it.id == 2 }
        assertEquals(2, task2.subtasks.size)
        addEditVm.initForEdit(task2)
        assertTrue(addEditVm.uiState.value.isEditMode)

        addEditVm.onTitleChange("Ôn chương 3 & 4 – Cấu trúc dữ liệu")
        addEditVm.onPriorityChange("high")
        addEditVm.saveTask { }

        val updatedTask2 = repo.tasks.value.first { it.id == 2 }
        assertEquals("Ôn chương 3 & 4 – Cấu trúc dữ liệu", updatedTask2.title)
        assertEquals("high", updatedTask2.priority)
        assertEquals(2, updatedTask2.subtasks.size)
    }

    @Test
    fun testTaskDetailViewModelSubtasksAndDelete() {
        val repo = createOfflineRepository()
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val listVm = TaskListViewModel(repo, scope)
        val detailVm = TaskDetailViewModel(repo, scope)

        listVm.loadTasks()
        detailVm.loadTaskDetail(2)

        val loaded = detailVm.uiState.value.task
        assertNotNull(loaded)
        assertEquals(2, loaded!!.id)
        assertEquals(2, loaded.subtasks.size)
        assertEquals(1, loaded.completedSubtasksCount)

        // Thêm việc nhỏ (PUT/PATCH)
        detailVm.onNewSubtaskTitleChange("Tổng hợp công thức")
        detailVm.addSubtask()
        assertEquals("", detailVm.uiState.value.newSubtaskTitle)
        assertEquals(3, detailVm.uiState.value.task!!.subtasks.size)

        // Đánh dấu việc nhỏ thứ 2 hoàn thành
        detailVm.toggleSubtask(1)
        assertEquals(2, detailVm.uiState.value.task!!.completedSubtasksCount)

        // Sửa tên việc nhỏ vừa thêm
        detailVm.editSubtask(2, "Tóm tắt cây nhị phân")
        assertEquals("Tóm tắt cây nhị phân", detailVm.uiState.value.task!!.subtasks[2].title)

        // Xóa việc nhỏ vừa thêm
        detailVm.deleteSubtask(2)
        assertEquals(2, detailVm.uiState.value.task!!.subtasks.size)

        // Đánh dấu hoàn thành công việc
        detailVm.toggleTaskCompletion()
        assertTrue(detailVm.uiState.value.task!!.done)
        assertEquals(3, listVm.incompleteTotalCount.value)

        // Xóa công việc (DELETE)
        var deletedCallbackInvoked = false
        detailVm.deleteTask { deletedCallbackInvoked = true }
        assertTrue(deletedCallbackInvoked)
        assertFalse(repo.tasks.value.any { it.id == 2 })
    }
}
