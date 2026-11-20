package com.example.uth_todo.data.repository

import com.example.uth_todo.data.api.TaskApiService
import com.example.uth_todo.data.model.ApiLogEntry
import com.example.uth_todo.data.model.Task
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Single Source of Truth Repository cho toàn bộ luồng dữ liệu MVVM (Home, TaskList, AddEdit, TaskDetail).
 * Mọi thao tác GET / POST / PUT / PATCH / DELETE đều cập nhật tập trung vào StateFlow `tasks`,
 * và phát thông báo dạng one-shot event qua `operationEvents` (không lặp lại khi đổi tab).
 */
class TaskRepository(
    val apiService: TaskApiService = TaskApiService()
) {
    private val loadMutex = Mutex()
    private val locallyMutatedIds = mutableSetOf<Int>()

    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isOperating = MutableStateFlow(false)
    val isOperating: StateFlow<Boolean> = _isOperating.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isUsingFallback = MutableStateFlow(false)
    val isUsingFallback: StateFlow<Boolean> = _isUsingFallback.asStateFlow()

    private val _operationEvents = Channel<String>(Channel.BUFFERED)
    val operationEvents: Flow<String> = _operationEvents.receiveAsFlow()

    private val _lastApiAction = MutableStateFlow("Sẵn sàng kết nối API: ${apiService.endpointUrl}")
    val lastApiAction: StateFlow<String> = _lastApiAction.asStateFlow()

    private val _apiLogs = MutableStateFlow<List<ApiLogEntry>>(emptyList())
    val apiLogs: StateFlow<List<ApiLogEntry>> = _apiLogs.asStateFlow()

    private fun recordLog(
        method: String,
        endpoint: String,
        statusCode: Int,
        isSuccess: Boolean,
        message: String
    ) {
        val entry = ApiLogEntry(
            method = method,
            endpoint = endpoint,
            statusCode = statusCode,
            isSuccess = isSuccess,
            message = message
        )
        _apiLogs.value = (listOf(entry) + _apiLogs.value).take(15)
        _lastApiAction.value = "[$method ${if (statusCode > 0) statusCode else "Offline"}] $message"
    }

    /**
     * [GET] Tải toàn bộ danh sách công việc khi mở màn hình
     */
    suspend fun loadTasks(force: Boolean = false) {
        loadMutex.withLock {
            if (!force && _tasks.value.isNotEmpty()) return
            _isLoading.value = true
            _errorMessage.value = null

            val result = apiService.fetchTasks()
            result.onSuccess { fetched ->
                _tasks.value = fetched
                _isUsingFallback.value = false
                _errorMessage.value = null
                recordLog(
                    method = "GET",
                    endpoint = "/mock/teach/tasks",
                    statusCode = 200,
                    isSuccess = true,
                    message = "Đã nạp thành công ${fetched.size} công việc từ máy chủ"
                )
            }.onFailure { error ->
                _tasks.value = apiService.fallbackTasks.toList()
                _isUsingFallback.value = true
                _errorMessage.value = error.localizedMessage ?: "Không thể kết nối đến máy chủ"
                recordLog(
                    method = "GET",
                    endpoint = "/mock/teach/tasks",
                    statusCode = 0,
                    isSuccess = false,
                    message = "Nạp ${apiService.fallbackTasks.size} việc dự phòng (${error.localizedMessage ?: "Offline"})"
                )
            }
            _isLoading.value = false
        }
    }

    /**
     * [GET] Làm mới dữ liệu danh sách (Pull-to-Refresh)
     */
    suspend fun refreshTasks() {
        _isRefreshing.value = true
        _isOperating.value = true
        val result = apiService.fetchTasks()
        result.onSuccess { fetched ->
            locallyMutatedIds.clear()
            _tasks.value = fetched
            _isUsingFallback.value = false
            _errorMessage.value = null
            recordLog(
                method = "GET",
                endpoint = "/mock/teach/tasks",
                statusCode = 200,
                isSuccess = true,
                message = "Làm mới thành công ${fetched.size} công việc"
            )
        }.onFailure { error ->
            if (_tasks.value.isEmpty()) {
                _tasks.value = apiService.fallbackTasks.toList()
                _isUsingFallback.value = true
            }
            _errorMessage.value = error.localizedMessage
            recordLog(
                method = "GET",
                endpoint = "/mock/teach/tasks",
                statusCode = 0,
                isSuccess = false,
                message = "Đang dùng ${_tasks.value.size} việc bộ nhớ đệm (${error.localizedMessage ?: "Offline"})"
            )
            _operationEvents.trySend("Không thể kết nối máy chủ, đang giữ dữ liệu cục bộ")
        }
        _isOperating.value = false
        _isRefreshing.value = false
    }

    /**
     * [GET] Lấy chi tiết 1 công việc theo ID: GET /mock/teach/tasks/{id}
     */
    suspend fun getTaskById(id: Int): Task? {
        _isOperating.value = true
        val result = apiService.getTaskById(id)
        var resolvedTask: Task? = null
        result.onSuccess { fetched ->
            val existingLocal = _tasks.value.find { it.id == id }
            if (id in locallyMutatedIds && existingLocal != null) {
                resolvedTask = existingLocal
            } else {
                resolvedTask = fetched
                val exists = _tasks.value.any { it.id == id }
                _tasks.value = if (exists) {
                    _tasks.value.map { if (it.id == id) fetched else it }
                } else {
                    listOf(fetched) + _tasks.value
                }
            }
            recordLog(
                method = "GET",
                endpoint = "/mock/teach/tasks/$id",
                statusCode = 200,
                isSuccess = true,
                message = "Lấy chi tiết #$id: \"${resolvedTask?.title ?: fetched.title}\""
            )
        }.onFailure { error ->
            val localTask = _tasks.value.find { it.id == id }
                ?: apiService.fallbackTasks.find { it.id == id }
            resolvedTask = localTask
            recordLog(
                method = "GET",
                endpoint = "/mock/teach/tasks/$id",
                statusCode = 0,
                isSuccess = localTask != null,
                message = "Chi tiết #$id từ bộ nhớ cục bộ (${error.localizedMessage ?: "Offline"})"
            )
        }
        _isOperating.value = false
        return resolvedTask
    }

    /**
     * [POST] Tạo mới công việc: POST /mock/teach/tasks
     */
    suspend fun createTask(task: Task): Task {
        _isOperating.value = true
        val result = apiService.createTask(task)
        var createdTask = task
        result.onSuccess { created ->
            createdTask = created
            locallyMutatedIds.add(created.id)
            val current = _tasks.value.toMutableList()
            current.removeAll { it.id == created.id }
            current.add(0, created)
            _tasks.value = current
            recordLog(
                method = "POST",
                endpoint = "/mock/teach/tasks",
                statusCode = 201,
                isSuccess = true,
                message = "Tạo mới #${created.id}: \"${created.title}\""
            )
            _operationEvents.trySend("Đã tạo công việc \"${created.title}\"")
        }.onFailure { error ->
            val fallbackId = (_tasks.value.maxOfOrNull { it.id } ?: 0) + 1
            val localTask = apiService.fallbackTasks.firstOrNull { it.title == task.title }
                ?: task.copy(id = fallbackId)
            createdTask = localTask
            locallyMutatedIds.add(localTask.id)
            val current = _tasks.value.toMutableList()
            current.removeAll { it.id == localTask.id }
            current.add(0, localTask)
            _tasks.value = current
            recordLog(
                method = "POST",
                endpoint = "/mock/teach/tasks",
                statusCode = 0,
                isSuccess = false,
                message = "Lưu cục bộ #${localTask.id}: \"${localTask.title}\" (${error.localizedMessage ?: "Offline"})"
            )
            _operationEvents.trySend("Đã lưu công việc \"${localTask.title}\" (Offline)")
        }
        _isOperating.value = false
        return createdTask
    }

    /**
     * [PUT / PATCH] Cập nhật công việc (tiêu đề, ghi chú, hạn, nhắc nhở, subtasks, done)
     */
    suspend fun updateTask(task: Task, notifyUser: Boolean = true): Task {
        _isOperating.value = true
        locallyMutatedIds.add(task.id)
        _tasks.value = _tasks.value.map { if (it.id == task.id) task else it }

        val result = apiService.updateTask(task)
        var finalTask = task
        result.onSuccess { updated ->
            finalTask = updated
            _tasks.value = _tasks.value.map { if (it.id == updated.id) updated else it }
            recordLog(
                method = "PUT",
                endpoint = "/mock/teach/tasks/${updated.id}",
                statusCode = 200,
                isSuccess = true,
                message = "Cập nhật #${updated.id}: \"${updated.title}\""
            )
            if (notifyUser) {
                _operationEvents.trySend("Đã cập nhật công việc \"${updated.title}\"")
            }
        }.onFailure { error ->
            recordLog(
                method = "PUT",
                endpoint = "/mock/teach/tasks/${task.id}",
                statusCode = 0,
                isSuccess = false,
                message = "Cập nhật cục bộ #${task.id}: \"${task.title}\" (${error.localizedMessage ?: "Offline"})"
            )
            if (notifyUser) {
                _operationEvents.trySend("Đã cập nhật công việc \"${task.title}\" (Offline)")
            }
        }
        _isOperating.value = false
        return finalTask
    }

    /**
     * [PATCH / PUT] Đảo nhanh trạng thái done của công việc
     */
    suspend fun toggleTaskDone(id: Int): Task? {
        val currentList = _tasks.value
        val target = currentList.find { it.id == id } ?: return null
        val updatedDone = !target.done
        val updatedTask = target.copy(done = updatedDone)
        locallyMutatedIds.add(id)
        _tasks.value = currentList.map { if (it.id == id) updatedTask else it }

        val result = apiService.updateTaskStatus(id, updatedDone)
        result.onSuccess {
            recordLog(
                method = "PATCH",
                endpoint = "/mock/teach/tasks/$id",
                statusCode = 200,
                isSuccess = true,
                message = "Đổi trạng thái #$id -> ${if (updatedDone) "Hoàn thành" else "Chưa xong"}"
            )
        }.onFailure {
            recordLog(
                method = "PATCH",
                endpoint = "/mock/teach/tasks/$id",
                statusCode = 0,
                isSuccess = false,
                message = "Đổi trạng thái cục bộ #$id -> ${if (updatedDone) "Hoàn thành" else "Chưa xong"}"
            )
        }
        return updatedTask
    }

    /**
     * [DELETE] Xóa công việc theo ID: DELETE /mock/teach/tasks/{id}
     */
    suspend fun deleteTask(id: Int): Boolean {
        _isOperating.value = true
        val deletedTitle = _tasks.value.find { it.id == id }?.title ?: "#$id"
        locallyMutatedIds.remove(id)
        _tasks.value = _tasks.value.filter { it.id != id }

        val result = apiService.deleteTask(id)
        result.onSuccess {
            recordLog(
                method = "DELETE",
                endpoint = "/mock/teach/tasks/$id",
                statusCode = 200,
                isSuccess = true,
                message = "Đã xóa #$id: \"$deletedTitle\""
            )
            _operationEvents.trySend("Đã xóa công việc \"$deletedTitle\"")
        }.onFailure { error ->
            recordLog(
                method = "DELETE",
                endpoint = "/mock/teach/tasks/$id",
                statusCode = 0,
                isSuccess = false,
                message = "Đã xóa cục bộ #$id: \"$deletedTitle\" (${error.localizedMessage ?: "Offline"})"
            )
            _operationEvents.trySend("Đã xóa công việc \"$deletedTitle\"")
        }
        _isOperating.value = false
        return true
    }

    /**
     * Khôi phục 6 công việc mẫu chuẩn
     */
    fun useFallbackData() {
        locallyMutatedIds.clear()
        apiService.resetFallbackTasks()
        _tasks.value = apiService.fallbackTasks.toList()
        _isUsingFallback.value = true
        _errorMessage.value = null
        recordLog(
            method = "GET",
            endpoint = "/mock/teach/tasks (Reset)",
            statusCode = 200,
            isSuccess = true,
            message = "Khôi phục 6 công việc mẫu chuẩn của bài tập"
        )
    }

    fun clearOperationMessage() {
        // No-op: operationEvents sử dụng Channel phát sự kiện một lần
    }
}
