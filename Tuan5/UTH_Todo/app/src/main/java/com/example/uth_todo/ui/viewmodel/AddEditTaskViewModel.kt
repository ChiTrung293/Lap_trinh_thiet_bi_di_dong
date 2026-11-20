package com.example.uth_todo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.uth_todo.data.model.Task
import com.example.uth_todo.data.repository.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddEditTaskUiState(
    val editingTaskId: Int? = null,
    val originalTask: Task? = null,
    val title: String = "",
    val note: String = "",
    val category: String = "study",     // "study" hoặc "life"
    val date: String = Task.todaySystemIsoDate(), // Mặc định ngày hiện tại của thiết bị
    val time: String = "19:00",
    val remind: Boolean = true,
    val priority: String = "medium",    // "low", "medium", "high"
    val isSaving: Boolean = false,
    val errorMessage: String? = null
) {
    val isEditMode: Boolean
        get() = editingTaskId != null

    val canSave: Boolean
        get() = title.isNotBlank() && !isSaving
}

/**
 * ViewModel chuyên trách cho Màn hình Thêm mới / Chỉnh sửa công việc theo kiến trúc MVVM.
 * - Tạo mới: mặc định chọn ngày hiện tại thực tế của thiết bị, gọi POST /mock/teach/tasks
 * - Chỉnh sửa: gọi PUT /mock/teach/tasks/{id} (bảo toàn done & subtasks hiện có)
 */
class AddEditTaskViewModel(
    val repository: TaskRepository = TaskRepository(),
    private val coroutineScopeOverride: CoroutineScope? = null
) : ViewModel() {

    private val scope: CoroutineScope = coroutineScopeOverride ?: viewModelScope

    private val _uiState = MutableStateFlow(AddEditTaskUiState())
    val uiState: StateFlow<AddEditTaskUiState> = _uiState.asStateFlow()

    fun initForCreate(defaultDate: String = Task.todaySystemIsoDate()) {
        _uiState.value = AddEditTaskUiState(
            editingTaskId = null,
            originalTask = null,
            title = "",
            note = "",
            category = "study",
            date = defaultDate,
            time = "19:00",
            remind = true,
            priority = "medium",
            isSaving = false,
            errorMessage = null
        )
    }

    fun initForEdit(task: Task) {
        _uiState.value = AddEditTaskUiState(
            editingTaskId = task.id,
            originalTask = task,
            title = task.title,
            note = task.note,
            category = if (task.isLife) "life" else "study",
            date = task.date.ifBlank { Task.todaySystemIsoDate() },
            time = task.time.ifBlank { "19:00" },
            remind = task.remind,
            priority = task.priority.lowercase().let {
                if (it in listOf("low", "medium", "high")) it else "medium"
            },
            isSaving = false,
            errorMessage = null
        )
    }

    fun onTitleChange(value: String) {
        _uiState.update {
            it.copy(
                title = value,
                errorMessage = if (value.isNotBlank()) null else it.errorMessage
            )
        }
    }

    fun onNoteChange(value: String) {
        _uiState.update { it.copy(note = value) }
    }

    fun onCategoryChange(category: String) {
        val normalized = if (
            category.equals("life", ignoreCase = true) ||
            category.contains("cuộc", ignoreCase = true)
        ) "life" else "study"
        _uiState.update { it.copy(category = normalized) }
    }

    fun onDateSelected(isoDate: String) {
        _uiState.update { it.copy(date = isoDate) }
    }

    fun onDatePresetSelected(date: String) {
        onDateSelected(date)
    }

    fun onTimeChange(time: String) {
        _uiState.update { it.copy(time = time) }
    }

    fun onRemindChange(remind: Boolean) {
        _uiState.update { it.copy(remind = remind) }
    }

    fun onPriorityChange(priority: String) {
        val normalized = when (priority.lowercase()) {
            "low", "thấp" -> "low"
            "high", "cao" -> "high"
            else -> "medium"
        }
        _uiState.update { it.copy(priority = normalized) }
    }

    fun saveTask(onSuccess: (Task) -> Unit) {
        val current = _uiState.value
        val trimmedTitle = current.title.trim()
        if (trimmedTitle.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Vui lòng nhập tên công việc") }
            return
        }
        if (current.isSaving) return

        scope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            val savedTask = if (current.isEditMode && current.originalTask != null) {
                val updated = current.originalTask.copy(
                    title = trimmedTitle,
                    note = current.note.trim(),
                    category = current.category,
                    date = current.date,
                    time = current.time,
                    remind = current.remind,
                    priority = current.priority
                )
                repository.updateTask(updated, notifyUser = true)
            } else {
                val newTask = Task(
                    id = 0,
                    title = trimmedTitle,
                    note = current.note.trim(),
                    category = current.category,
                    date = current.date,
                    time = current.time,
                    remind = current.remind,
                    priority = current.priority,
                    done = false,
                    subtasks = emptyList()
                )
                repository.createTask(newTask)
            }
            _uiState.update { it.copy(isSaving = false) }
            onSuccess(savedTask)
        }
    }
}
