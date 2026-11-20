package com.example.uth_todo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.uth_todo.data.api.TaskApiService
import com.example.uth_todo.data.model.ApiLogEntry
import com.example.uth_todo.data.model.Subtask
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
 * ViewModel cho màn hình Trang chủ theo kiến trúc MVVM, kết nối với TaskRepository dùng chung.
 * Hỗ trợ đầy đủ các phương thức REST API: GET, POST, PUT, PATCH, DELETE.
 */
class HomeViewModel(
    val repository: TaskRepository = TaskRepository(),
    private val coroutineScopeOverride: CoroutineScope? = null
) : ViewModel() {

    private val scope: CoroutineScope = coroutineScopeOverride ?: viewModelScope

    val apiService: TaskApiService
        get() = repository.apiService

    val selectedDate: String = "2026-10-20"
    val displayHeaderDate: String = "Thứ Ba, 20 tháng 10"

    val isLoading: StateFlow<Boolean> = repository.isLoading
    val isRefreshing: StateFlow<Boolean> = repository.isRefreshing
    val isOperating: StateFlow<Boolean> = repository.isOperating
    val errorMessage: StateFlow<String?> = repository.errorMessage
    val operationEvents: Flow<String> = repository.operationEvents
    val lastApiAction: StateFlow<String> = repository.lastApiAction
    val apiLogs: StateFlow<List<ApiLogEntry>> = repository.apiLogs
    val isUsingFallback: StateFlow<Boolean> = repository.isUsingFallback
    val allTasks: StateFlow<List<Task>> = repository.tasks

    // Bộ lọc danh sách (tương thích ngược)
    private val _categoryFilter = MutableStateFlow("Tất cả")
    val categoryFilter: StateFlow<String> = _categoryFilter.asStateFlow()

    private val _statusFilter = MutableStateFlow("Tất cả")
    val statusFilter: StateFlow<String> = _statusFilter.asStateFlow()

    private val _dateFilter = MutableStateFlow("Tất cả")
    val dateFilter: StateFlow<String> = _dateFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val filteredTasks: StateFlow<List<Task>> = combine(
        allTasks,
        _categoryFilter,
        _statusFilter,
        _dateFilter,
        _searchQuery
    ) { tasks, category, status, dateMode, query ->
        tasks.filter { task ->
            val matchCat = when (category) {
                "Học tập" -> task.isStudy
                "Cuộc sống" -> task.isLife
                else -> true
            }
            val matchStatus = when (status) {
                "Chưa xong" -> !task.done
                "Đã xong" -> task.done
                else -> true
            }
            val matchDate = when (dateMode) {
                "Hôm nay" -> task.date == selectedDate
                else -> true
            }
            val matchQuery = if (query.isBlank()) {
                true
            } else {
                task.title.contains(query, ignoreCase = true) ||
                    task.note.contains(query, ignoreCase = true) ||
                    task.subtasks.any { it.title.contains(query, ignoreCase = true) }
            }
            matchCat && matchStatus && matchDate && matchQuery
        }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    // 1. Danh sách "Việc hôm nay" (lọc date == "2026-10-20")
    val todayTasks: StateFlow<List<Task>> = allTasks.map { list ->
        list.filter { it.date == selectedDate }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    // 2. Tổng số việc hôm nay
    val totalTodayCount: StateFlow<Int> = todayTasks.map { it.size }
        .stateIn(scope, SharingStarted.Eagerly, 0)

    // 3. Số việc hôm nay đã hoàn thành
    val completedTodayCount: StateFlow<Int> = todayTasks.map { list ->
        list.count { it.done }
    }.stateIn(scope, SharingStarted.Eagerly, 0)

    // 4. Phần trăm tiến độ (0 - 100%)
    val progressPercent: StateFlow<Int> = todayTasks.map { list ->
        val total = list.size
        val completed = list.count { it.done }
        if (total > 0) (completed * 100) / total else 0
    }.stateIn(scope, SharingStarted.Eagerly, 0)

    // 5. Tỉ lệ tiến độ dạng Float (0.0f - 1.0f) cho CircularProgressIndicator
    val progressRatio: StateFlow<Float> = todayTasks.map { list ->
        val total = list.size
        val completed = list.count { it.done }
        if (total > 0) completed.toFloat() / total.toFloat() else 0f
    }.stateIn(scope, SharingStarted.Eagerly, 0f)

    // 6. Thông điệp khích lệ theo progressPercent
    val motivationalQuote: StateFlow<String> = progressPercent.map { percent ->
        when {
            percent == 0 -> "Bắt đầu ngày mới năng suất nhé!"
            percent in 1..49 -> "Khởi đầu tốt đẹp, tiếp tục nhé!"
            percent in 50..99 -> "Đã hơn nửa chặng, cố lên!"
            else -> "Xuất sắc! Bạn đã hoàn thành mọi việc!"
        }
    }.stateIn(scope, SharingStarted.Eagerly, "Đã hơn nửa chặng, cố lên!")

    // 7. Số việc chưa hoàn thành thuộc danh mục "Học tập" trên toàn bộ allTasks
    val remainingStudyCount: StateFlow<Int> = allTasks.map { list ->
        list.count { it.isStudy && !it.done }
    }.stateIn(scope, SharingStarted.Eagerly, 0)

    // 8. Số việc chưa hoàn thành thuộc danh mục "Cuộc sống" trên toàn bộ allTasks
    val remainingLifeCount: StateFlow<Int> = allTasks.map { list ->
        list.count { it.isLife && !it.done }
    }.stateIn(scope, SharingStarted.Eagerly, 0)

    init {
        loadTasks()
    }

    fun setCategoryFilter(category: String) {
        _categoryFilter.value = category
    }

    fun setStatusFilter(status: String) {
        _statusFilter.value = status
    }

    fun setDateFilter(dateMode: String) {
        _dateFilter.value = dateMode
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    /**
     * [GET] Tải danh sách công việc từ Mock API khi màn hình khởi tạo
     */
    fun loadTasks() {
        scope.launch {
            repository.loadTasks(force = false)
        }
    }

    /**
     * [GET] Kéo xuống để làm mới (Pull-to-refresh) hoặc bấm nút Refresh GET
     */
    fun refreshTasks() {
        scope.launch {
            repository.refreshTasks()
        }
    }

    /**
     * [GET] Lấy thông tin chi tiết của 1 công việc theo ID từ máy chủ
     */
    fun getTaskById(id: Int, onResult: ((Task?) -> Unit)? = null) {
        scope.launch {
            val task = repository.getTaskById(id)
            onResult?.invoke(task)
        }
    }

    /**
     * [POST] Thêm công việc mới qua REST API
     */
    fun createTask(
        title: String,
        category: String,
        time: String = "09:00",
        date: String = selectedDate,
        priority: String = "medium",
        note: String = "",
        remind: Boolean = true,
        subtasks: List<Subtask> = emptyList(),
        onResult: ((Task) -> Unit)? = null
    ) {
        scope.launch {
            val normalizedCat = if (
                category.contains("cuộc", ignoreCase = true) ||
                category.equals("life", ignoreCase = true)
            ) "life" else "study"

            val newTask = Task(
                id = 0,
                title = title,
                category = normalizedCat,
                time = time,
                date = date,
                priority = priority,
                note = note,
                remind = remind,
                done = false,
                subtasks = subtasks
            )
            val created = repository.createTask(newTask)
            onResult?.invoke(created)
        }
    }

    /**
     * [POST] Tạo nhanh công việc mẫu để kiểm tra phương thức POST
     */
    fun createSampleTask() {
        val samples = listOf(
            Triple("Ôn tập RESTful API (GET/POST/PUT/DELETE)", "study", listOf(
                Subtask("Kiểm tra phương thức GET & POST", true),
                Subtask("Kiểm tra phương thức PUT & DELETE", false)
            )),
            Triple("Làm bài tập Jetpack Compose Tuần 04", "study", listOf(
                Subtask("Thiết kế HomeScreen chuẩn Prototype", true),
                Subtask("Kết nối ViewModel & StateFlow", true)
            )),
            Triple("Chạy bộ buổi chiều quanh khuôn viên UTH", "life", emptyList()),
            Triple("Chuẩn bị slide thuyết trình nhóm", "study", listOf(
                Subtask("Soạn nội dung demo", false)
            )),
            Triple("Mua trái cây và sữa tươi cho tuần mới", "life", emptyList())
        )
        val (sampleTitle, sampleCat, sampleSubtasks) = samples.random()
        val tag = (System.currentTimeMillis() % 900) + 100
        createTask(
            title = "$sampleTitle #$tag",
            category = sampleCat,
            time = "16:30",
            date = selectedDate,
            priority = "high",
            note = "Công việc được tạo tự động bằng phương thức HTTP POST",
            remind = true,
            subtasks = sampleSubtasks
        )
    }

    /**
     * [PUT] Cập nhật toàn bộ thông tin của công việc
     */
    fun updateTask(
        task: Task,
        onResult: ((Boolean) -> Unit)? = null
    ) {
        scope.launch {
            repository.updateTask(task)
            onResult?.invoke(true)
        }
    }

    /**
     * [PATCH / PUT] Đảo trạng thái done (true <-> false) của công việc
     */
    fun toggleTaskDone(id: Int) {
        scope.launch {
            repository.toggleTaskDone(id)
        }
    }

    /**
     * [PUT] Đảo trạng thái hoàn thành của 1 Subtask con bên trong Task
     */
    fun toggleSubtaskDone(taskId: Int, subtaskIndex: Int) {
        val target = allTasks.value.find { it.id == taskId } ?: return
        if (subtaskIndex !in target.subtasks.indices) return

        val updatedSubtasks = target.subtasks.mapIndexed { idx, sub ->
            if (idx == subtaskIndex) sub.copy(done = !sub.done) else sub
        }
        updateTask(target.copy(subtasks = updatedSubtasks))
    }

    /**
     * [PUT] Cập nhật nhanh công việc đầu tiên để kiểm tra phương thức PUT
     */
    fun updateFirstTask() {
        val first = todayTasks.value.firstOrNull() ?: allTasks.value.firstOrNull() ?: return
        val newTitle = if (first.title.endsWith(" (Đã cập nhật PUT)")) {
            first.title.removeSuffix(" (Đã cập nhật PUT)")
        } else {
            "${first.title} (Đã cập nhật PUT)"
        }
        val newPriority = when (first.priority) {
            "low" -> "medium"
            "medium" -> "high"
            else -> "low"
        }
        updateTask(first.copy(title = newTitle, priority = newPriority))
    }

    /**
     * [DELETE] Xóa công việc trên máy chủ theo ID
     */
    fun deleteTask(
        id: Int,
        onResult: ((Boolean) -> Unit)? = null
    ) {
        scope.launch {
            val ok = repository.deleteTask(id)
            onResult?.invoke(ok)
        }
    }

    /**
     * [DELETE] Xóa nhanh công việc cuối cùng trong danh sách để kiểm tra phương thức DELETE
     */
    fun deleteLastTask() {
        val last = todayTasks.value.lastOrNull() ?: allTasks.value.lastOrNull() ?: return
        deleteTask(last.id)
    }

    fun clearOperationMessage() {
        repository.clearOperationMessage()
    }

    fun useFallbackData() {
        repository.useFallbackData()
    }

    fun retry() {
        scope.launch {
            repository.loadTasks(force = true)
        }
    }
}
