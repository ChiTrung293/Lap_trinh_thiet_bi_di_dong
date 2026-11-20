package com.example.uth_todo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.uth_todo.data.model.Subtask
import com.example.uth_todo.data.model.Task
import com.example.uth_todo.data.repository.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskDetailUiState(
    val taskId: Int = 0,
    val task: Task? = null,
    val isLoading: Boolean = false,
    val isOperating: Boolean = false,
    val newSubtaskTitle: String = "",
    val errorMessage: String? = null
)

/**
 * ViewModel chuyên trách cho Flow Chi tiết công việc (UI + API) theo kiến trúc MVVM:
 * - GET /mock/teach/tasks/{id} khi mở màn hình chi tiết
 * - PATCH / PUT khi thêm, sửa, đánh dấu hoặc xóa việc nhỏ (Subtask), hoặc đổi trạng thái hoàn thành
 * - DELETE /mock/teach/tasks/{id} khi bấm Xóa công việc
 */
class TaskDetailViewModel(
    val repository: TaskRepository = TaskRepository(),
    private val coroutineScopeOverride: CoroutineScope? = null
) : ViewModel() {

    private val scope: CoroutineScope = coroutineScopeOverride ?: viewModelScope

    private val _uiState = MutableStateFlow(TaskDetailUiState())
    val uiState: StateFlow<TaskDetailUiState> = _uiState.asStateFlow()

    private val _events = Channel<String>(Channel.BUFFERED)
    val events: Flow<String> = _events.receiveAsFlow()

    init {
        scope.launch {
            repository.tasks.collect { tasks ->
                val targetId = _uiState.value.taskId
                if (targetId > 0) {
                    val matched = tasks.find { it.id == targetId }
                    if (matched != null) {
                        _uiState.update { it.copy(task = matched) }
                    }
                }
            }
        }
    }

    /**
     * [GET /tasks/{id}] Tải chi tiết công việc từ server (hiển thị bản cache ngay nếu có)
     */
    fun loadTaskDetail(id: Int) {
        val cached = repository.tasks.value.find { it.id == id }
        _uiState.update {
            it.copy(
                taskId = id,
                task = cached,
                isLoading = cached == null,
                newSubtaskTitle = "",
                errorMessage = null
            )
        }

        scope.launch {
            val fetched = repository.getTaskById(id)
            _uiState.update { current ->
                current.copy(
                    task = fetched ?: current.task,
                    isLoading = false,
                    errorMessage = if (fetched == null && current.task == null) {
                        "Không tìm thấy công việc #$id"
                    } else null
                )
            }
        }
    }

    fun onNewSubtaskTitleChange(value: String) {
        _uiState.update { it.copy(newSubtaskTitle = value) }
    }

    /**
     * [PUT / PATCH] Thêm việc nhỏ (Subtask) mới
     */
    fun addSubtask() {
        val currentTask = _uiState.value.task ?: return
        val trimmed = _uiState.value.newSubtaskTitle.trim()
        if (trimmed.isEmpty()) return

        val updatedSubtasks = currentTask.subtasks + Subtask(title = trimmed, done = false)
        val updatedTask = currentTask.copy(subtasks = updatedSubtasks)
        _uiState.update { it.copy(task = updatedTask, newSubtaskTitle = "", isOperating = true) }

        scope.launch {
            val saved = repository.updateTask(updatedTask, notifyUser = false)
            _uiState.update { it.copy(task = saved, isOperating = false) }
            _events.trySend("Đã thêm việc nhỏ \"$trimmed\"")
        }
    }

    /**
     * [PUT / PATCH] Đánh dấu hoàn thành / chưa xong một việc nhỏ
     */
    fun toggleSubtask(index: Int) {
        val currentTask = _uiState.value.task ?: return
        if (index !in currentTask.subtasks.indices) return

        val updatedSubtasks = currentTask.subtasks.mapIndexed { idx, sub ->
            if (idx == index) sub.copy(done = !sub.done) else sub
        }
        val updatedTask = currentTask.copy(subtasks = updatedSubtasks)
        _uiState.update { it.copy(task = updatedTask, isOperating = true) }

        scope.launch {
            val saved = repository.updateTask(updatedTask, notifyUser = false)
            _uiState.update { it.copy(task = saved, isOperating = false) }
        }
    }

    /**
     * [PUT / PATCH] Đổi tên một việc nhỏ
     */
    fun editSubtask(index: Int, newTitle: String) {
        val currentTask = _uiState.value.task ?: return
        val trimmed = newTitle.trim()
        if (index !in currentTask.subtasks.indices || trimmed.isEmpty()) return

        val updatedSubtasks = currentTask.subtasks.mapIndexed { idx, sub ->
            if (idx == index) sub.copy(title = trimmed) else sub
        }
        val updatedTask = currentTask.copy(subtasks = updatedSubtasks)
        _uiState.update { it.copy(task = updatedTask, isOperating = true) }

        scope.launch {
            val saved = repository.updateTask(updatedTask, notifyUser = false)
            _uiState.update { it.copy(task = saved, isOperating = false) }
            _events.trySend("Đã cập nhật việc nhỏ")
        }
    }

    /**
     * [PUT / PATCH] Xóa một việc nhỏ
     */
    fun deleteSubtask(index: Int) {
        val currentTask = _uiState.value.task ?: return
        if (index !in currentTask.subtasks.indices) return

        val updatedSubtasks = currentTask.subtasks.filterIndexed { idx, _ -> idx != index }
        val updatedTask = currentTask.copy(subtasks = updatedSubtasks)
        _uiState.update { it.copy(task = updatedTask, isOperating = true) }

        scope.launch {
            val saved = repository.updateTask(updatedTask, notifyUser = false)
            _uiState.update { it.copy(task = saved, isOperating = false) }
            _events.trySend("Đã xóa việc nhỏ")
        }
    }

    /**
     * [PATCH / PUT] Đánh dấu hoàn thành hoặc chưa hoàn thành toàn bộ công việc
     */
    fun toggleTaskCompletion() {
        val currentTask = _uiState.value.task ?: return
        scope.launch {
            _uiState.update { it.copy(isOperating = true) }
            val updated = repository.toggleTaskDone(currentTask.id)
            _uiState.update {
                it.copy(
                    task = updated ?: currentTask.copy(done = !currentTask.done),
                    isOperating = false
                )
            }
            _events.trySend(
                if (updated?.done == true) "Đã đánh dấu hoàn thành" else "Đã chuyển về chưa xong"
            )
        }
    }

    /**
     * [DELETE] Xóa công việc khỏi hệ thống
     */
    fun deleteTask(onDeleted: () -> Unit) {
        val currentTask = _uiState.value.task ?: return
        scope.launch {
            _uiState.update { it.copy(isOperating = true) }
            repository.deleteTask(currentTask.id)
            _uiState.update { it.copy(isOperating = false) }
            onDeleted()
        }
    }
}
