package com.example.uth_todo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.uth_todo.data.model.Task
import com.example.uth_todo.data.repository.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel chuyên trách cho Flow Danh sách công việc (UI + API) theo kiến trúc MVVM.
 * Tự động phân nhóm thành "CẦN LÀM" (done == false) và "ĐÃ XONG" (done == true),
 * hỗ trợ tìm kiếm, lọc theo danh mục ("Tất cả", "Học tập", "Cuộc sống") và kéo làm mới GET /tasks.
 */
class TaskListViewModel(
    val repository: TaskRepository = TaskRepository(),
    private val coroutineScopeOverride: CoroutineScope? = null
) : ViewModel() {

    private val scope: CoroutineScope = coroutineScopeOverride ?: viewModelScope

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Tất cả")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    val allTasks: StateFlow<List<Task>> = repository.tasks
    val isLoading: StateFlow<Boolean> = repository.isLoading
    val isRefreshing: StateFlow<Boolean> = repository.isRefreshing
    val isOperating: StateFlow<Boolean> = repository.isOperating
    val errorMessage: StateFlow<String?> = repository.errorMessage
    val operationEvents: Flow<String> = repository.operationEvents

    /** Tổng số việc chưa hoàn thành trên toàn bộ danh sách (VD: "4 việc chưa xong") */
    val incompleteTotalCount: StateFlow<Int> = repository.tasks.map { list ->
        list.count { !it.done }
    }.stateIn(scope, SharingStarted.Eagerly, 0)

    private val filteredTasks: StateFlow<List<Task>> = combine(
        repository.tasks,
        _selectedCategory,
        _searchQuery
    ) { tasks, category, query ->
        tasks.filter { task ->
            val matchesCategory = when (category) {
                "Học tập" -> task.isStudy
                "Cuộc sống" -> task.isLife
                else -> true
            }
            val matchesQuery = if (query.isBlank()) {
                true
            } else {
                task.title.contains(query, ignoreCase = true) ||
                    task.note.contains(query, ignoreCase = true) ||
                    task.subtasks.any { it.title.contains(query, ignoreCase = true) }
            }
            matchesCategory && matchesQuery
        }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    /** Nhóm "CẦN LÀM" */
    val todoTasks: StateFlow<List<Task>> = filteredTasks.map { list ->
        list.filter { !it.done }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    /** Nhóm "ĐÃ XONG" */
    val doneTasks: StateFlow<List<Task>> = filteredTasks.map { list ->
        list.filter { it.done }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    fun loadTasks(force: Boolean = false) {
        scope.launch {
            repository.loadTasks(force = force)
        }
    }

    fun refreshTasks() {
        scope.launch {
            repository.refreshTasks()
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onCategorySelected(category: String) {
        _selectedCategory.value = category
    }

    fun toggleTaskDone(id: Int) {
        scope.launch {
            repository.toggleTaskDone(id)
        }
    }

    fun deleteTask(id: Int) {
        scope.launch {
            repository.deleteTask(id)
        }
    }

    fun clearOperationMessage() {
        repository.clearOperationMessage()
    }
}

