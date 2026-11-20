package com.example.uth_todo.data.api

import com.example.uth_todo.data.model.Subtask
import com.example.uth_todo.data.model.Task
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Service giao tiếp REST API tích hợp đầy đủ các phương thức chuẩn RESTful:
 * - GET:    Lấy danh sách công việc (fetchTasks / getTasks) và lấy chi tiết theo ID (getTaskById)
 * - POST:   Thêm mới công việc lên máy chủ (createTask / postTask)
 * - PUT:    Cập nhật toàn bộ thông tin công việc (updateTask / putTask / updateTaskPut)
 * - PATCH:  Cập nhật một phần hoặc trạng thái công việc (updateTaskPatch / updateTaskStatus)
 * - DELETE: Xóa công việc trên máy chủ theo ID (deleteTask)
 *
 * Cấu hình API mặc định:
 * - Endpoint: https://share.tryapps.store/mock/teach/tasks
 * - Header:   Authorization: Bearer TuanTruong-uth-student
 */
class TaskApiService(
    val endpointUrl: String = DEFAULT_ENDPOINT_URL,
    val authToken: String = DEFAULT_BEARER_TOKEN,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    companion object {
        const val DEFAULT_ENDPOINT_URL = "https://share.tryapps.store/mock/teach/tasks"
        const val DEFAULT_BEARER_TOKEN = "TuanTruong-uth-student"
        const val TIMEOUT_MS = 10_000
    }

    /**
     * Mảng 6 công việc mẫu chuẩn từ API làm dữ liệu dự phòng (fallback) nếu mất kết nối
     * hoặc server gặp lỗi (HTTP 500, timeout).
     */
    val fallbackTasks: MutableList<Task> = createDefaultSampleTasks().toMutableList()

    fun resetFallbackTasks() {
        fallbackTasks.clear()
        fallbackTasks.addAll(createDefaultSampleTasks())
    }

    private fun createDefaultSampleTasks(): List<Task> = listOf(
        Task(
            id = 4,
            title = "Tập thể dục 30 phút",
            note = "",
            category = "life",
            date = "2026-10-20",
            time = "06:30",
            priority = "medium",
            remind = true,
            done = true,
            subtasks = emptyList()
        ),
        Task(
            id = 1,
            title = "Nộp bài tập Lập trình di động",
            note = "Nộp file .zip lên hệ thống của trường. Nhớ kèm ảnh chụp màn hình app.",
            category = "study",
            date = "2026-10-20",
            time = "09:00",
            priority = "high",
            remind = true,
            done = true,
            subtasks = listOf(
                Subtask(title = "Hoàn thiện màn hình đăng nhập", done = true),
                Subtask(title = "Chụp ảnh màn hình app", done = true),
                Subtask(title = "Nén file và nộp bài", done = true)
            )
        ),
        Task(
            id = 2,
            title = "Ôn chương 3 – Cấu trúc dữ liệu",
            note = "Tập trung phần cây nhị phân và bảng băm.",
            category = "study",
            date = "2026-10-20",
            time = "14:00",
            priority = "medium",
            remind = true,
            done = false,
            subtasks = listOf(
                Subtask(title = "Đọc lại slide bài giảng", done = true),
                Subtask(title = "Làm 10 bài tập cuối chương", done = false)
            )
        ),
        Task(
            id = 3,
            title = "Đi chợ mua đồ cho tuần",
            note = "",
            category = "life",
            date = "2026-10-20",
            time = "17:30",
            priority = "low",
            remind = false,
            done = false,
            subtasks = emptyList()
        ),
        Task(
            id = 6,
            title = "Gọi điện về nhà",
            note = "",
            category = "life",
            date = "2026-10-21",
            time = "21:00",
            priority = "low",
            remind = true,
            done = false,
            subtasks = emptyList()
        ),
        Task(
            id = 5,
            title = "Họp nhóm đồ án",
            note = "Chuẩn bị phần demo giao diện.",
            category = "study",
            date = "2026-10-25",
            time = "20:00",
            priority = "high",
            remind = true,
            done = false,
            subtasks = emptyList()
        )
    )

    // =========================================================================
    // 1. PHƯƠNG THỨC GET (Lấy danh sách & chi tiết công việc)
    // =========================================================================

    /**
     * [GET] Lấy toàn bộ danh sách công việc
     * Endpoint: GET https://share.tryapps.store/mock/teach/tasks
     * Header: Authorization: Bearer TuanTruong-uth-student
     */
    suspend fun getTasks(): Result<List<Task>> = fetchTasks()

    suspend fun fetchTasks(): Result<List<Task>> = withContext(ioDispatcher) {
        var connection: HttpURLConnection? = null
        try {
            connection = createHttpConnection(endpointUrl, "GET")
            val responseCode = connection.responseCode
            if (responseCode in 200..299) {
                val responseText = readStream(connection.inputStream)
                val taskList = parseTaskListResponse(responseText)
                if (taskList.isNotEmpty()) {
                    fallbackTasks.clear()
                    fallbackTasks.addAll(taskList)
                }
                Result.success(taskList)
            } else {
                val errorBody = readStream(connection.errorStream ?: connection.inputStream)
                Result.failure(Exception("Lỗi GET danh sách (HTTP $responseCode): $errorBody"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * [GET] Lấy chi tiết 1 công việc theo ID
     * Endpoint: GET https://share.tryapps.store/mock/teach/tasks/{id}
     * Tự động tương thích nếu server trả về JSONObject hoặc JSONArray
     */
    suspend fun getTaskById(id: Int): Result<Task> = withContext(ioDispatcher) {
        var connection: HttpURLConnection? = null
        val localFallback = fallbackTasks.find { it.id == id }
        try {
            connection = createHttpConnection("$endpointUrl/$id", "GET")
            val responseCode = connection.responseCode
            if (responseCode in 200..299) {
                val responseText = readStream(connection.inputStream).trim()
                val task = when {
                    responseText.startsWith("{") -> {
                        val jsonObject = JSONObject(responseText)
                        Task.fromJson(jsonObject, localFallback)
                    }
                    responseText.startsWith("[") -> {
                        val list = parseTaskListResponse(responseText)
                        list.find { it.id == id } ?: localFallback
                            ?: throw Exception("Không tìm thấy công việc #$id trong danh sách")
                    }
                    else -> localFallback ?: throw Exception("Dữ liệu phản hồi GET #$id rỗng")
                }
                updateFallbackTask(task)
                Result.success(task)
            } else {
                // Nếu endpoint /tasks/{id} không tách riêng trên mock server, thử tìm từ GET /tasks
                val listResult = fetchTasks()
                val matched = listResult.getOrNull()?.find { it.id == id }
                if (matched != null) {
                    Result.success(matched)
                } else {
                    val errorBody = readStream(connection.errorStream ?: connection.inputStream)
                    Result.failure(Exception("Lỗi GET chi tiết công việc #$id (HTTP $responseCode): $errorBody"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    // =========================================================================
    // 2. PHƯƠNG THỨC POST (Thêm mới công việc)
    // =========================================================================

    /**
     * [POST] Tạo công việc mới lên máy chủ
     * Endpoint: POST https://share.tryapps.store/mock/teach/tasks
     * Header: Authorization: Bearer TuanTruong-uth-student
     * Body: JSON đại diện công việc
     */
    suspend fun postTask(task: Task): Result<Task> = createTask(task)

    suspend fun createTask(task: Task): Result<Task> = withContext(ioDispatcher) {
        var connection: HttpURLConnection? = null
        val nextId = if (task.id > 0) task.id else (fallbackTasks.maxOfOrNull { it.id } ?: 0) + 1
        val taskWithId = task.copy(id = nextId)
        try {
            connection = createHttpConnection(endpointUrl, "POST")
            connection.doOutput = true

            val jsonBody = task.toJson().apply {
                if (task.id <= 0) remove("id")
            }.toString()

            writeStream(connection, jsonBody)

            val responseCode = connection.responseCode
            if (responseCode in 200..299) {
                val responseText = readStream(connection.inputStream).trim()
                val serverId = if (responseText.isNotBlank() && responseText.startsWith("{")) {
                    JSONObject(responseText).optInt("id", 0)
                } else 0
                val assignedId = if (serverId > 0 && fallbackTasks.none { it.id == serverId }) {
                    serverId
                } else {
                    nextId
                }
                // Giữ nguyên dữ liệu người dùng nhập (title, date, time, priority...) thay vì bị mock server tĩnh ghi đè
                val createdTask = task.copy(id = assignedId)
                updateFallbackTask(createdTask)
                Result.success(createdTask)
            } else {
                val errorBody = readStream(connection.errorStream ?: connection.inputStream)
                updateFallbackTask(taskWithId)
                Result.failure(Exception("Lỗi POST công việc mới (HTTP $responseCode): $errorBody"))
            }
        } catch (e: Exception) {
            // Khi mất mạng hoặc timeout, vẫn lưu vào bộ nhớ fallback để trải nghiệm không gián đoạn
            updateFallbackTask(taskWithId)
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    // =========================================================================
    // 3. PHƯƠNG THỨC PUT & PATCH (Cập nhật công việc)
    // =========================================================================

    /**
     * [PUT] Cập nhật toàn bộ thông tin công việc theo chuẩn RESTful
     * Endpoint: PUT https://share.tryapps.store/mock/teach/tasks/{id}
     * Tự động tương thích sang PATCH nếu máy chủ trả về HTTP 405 Method Not Allowed
     */
    suspend fun putTask(id: Int, task: Task): Result<Task> = updateTask(task.copy(id = id))

    suspend fun updateTask(task: Task): Result<Task> = withContext(ioDispatcher) {
        // Ưu tiên thực thi chuẩn HTTP PUT trước
        val putResult = updateTaskPut(task)
        if (putResult.isSuccess) {
            return@withContext putResult
        }

        // Nếu máy chủ trả về 405 Method Not Allowed, tự động gọi PATCH để đảm bảo thành công
        val errMessage = putResult.exceptionOrNull()?.message ?: ""
        if (errMessage.contains("405")) {
            val patchResult = updateTaskPatch(task)
            if (patchResult.isSuccess) {
                return@withContext patchResult
            }
        }

        updateFallbackTask(task)
        putResult
    }

    /**
     * [PUT] Gửi yêu cầu HTTP PUT chuẩn
     * Endpoint: PUT https://share.tryapps.store/mock/teach/tasks/{id}
     */
    suspend fun updateTaskPut(task: Task): Result<Task> = withContext(ioDispatcher) {
        var connection: HttpURLConnection? = null
        try {
            connection = createHttpConnection("$endpointUrl/${task.id}", "PUT")
            connection.doOutput = true

            writeStream(connection, task.toJson().toString())

            val responseCode = connection.responseCode
            if (responseCode in 200..299) {
                readStream(connection.inputStream)
                updateFallbackTask(task)
                Result.success(task)
            } else {
                val errorBody = readStream(connection.errorStream ?: connection.inputStream)
                updateFallbackTask(task)
                Result.failure(Exception("Lỗi PUT cập nhật công việc #${task.id} (HTTP $responseCode): $errorBody"))
            }
        } catch (e: Exception) {
            updateFallbackTask(task)
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * [PATCH] Cập nhật một phần thông tin công việc
     * Endpoint: PATCH https://share.tryapps.store/mock/teach/tasks/{id}
     */
    suspend fun updateTaskPatch(task: Task): Result<Task> = withContext(ioDispatcher) {
        var connection: HttpURLConnection? = null
        try {
            connection = createHttpConnection("$endpointUrl/${task.id}", "PATCH")
            connection.doOutput = true

            writeStream(connection, task.toJson().toString())

            val responseCode = connection.responseCode
            if (responseCode in 200..299) {
                readStream(connection.inputStream)
                updateFallbackTask(task)
                Result.success(task)
            } else {
                val errorBody = readStream(connection.errorStream ?: connection.inputStream)
                updateFallbackTask(task)
                Result.failure(Exception("Lỗi PATCH công việc #${task.id} (HTTP $responseCode): $errorBody"))
            }
        } catch (e: Exception) {
            updateFallbackTask(task)
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * [PUT / PATCH] Cập nhật nhanh trạng thái hoàn thành (done) của công việc
     * Endpoint: PUT/PATCH https://share.tryapps.store/mock/teach/tasks/{id}
     */
    suspend fun updateTaskStatus(id: Int, isDone: Boolean): Result<Boolean> = withContext(ioDispatcher) {
        val existingTask = fallbackTasks.find { it.id == id }
        if (existingTask != null) {
            val updatedTask = existingTask.copy(done = isDone)
            val putRes = updateTask(updatedTask)
            if (putRes.isSuccess) {
                return@withContext Result.success(true)
            }
        }

        var connection: HttpURLConnection? = null
        try {
            connection = createHttpConnection("$endpointUrl/$id", "PATCH")
            connection.doOutput = true

            val body = JSONObject().apply { put("done", isDone) }.toString()
            writeStream(connection, body)

            val responseCode = connection.responseCode
            if (responseCode in 200..299) {
                val idx = fallbackTasks.indexOfFirst { it.id == id }
                if (idx != -1) {
                    fallbackTasks[idx] = fallbackTasks[idx].copy(done = isDone)
                }
                Result.success(true)
            } else {
                val errorBody = readStream(connection.errorStream ?: connection.inputStream)
                val idx = fallbackTasks.indexOfFirst { it.id == id }
                if (idx != -1) {
                    fallbackTasks[idx] = fallbackTasks[idx].copy(done = isDone)
                }
                Result.failure(Exception("Lỗi cập nhật trạng thái (HTTP $responseCode): $errorBody"))
            }
        } catch (e: Exception) {
            val idx = fallbackTasks.indexOfFirst { it.id == id }
            if (idx != -1) {
                fallbackTasks[idx] = fallbackTasks[idx].copy(done = isDone)
            }
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    // =========================================================================
    // 4. PHƯƠNG THỨC DELETE (Xóa công việc)
    // =========================================================================

    /**
     * [DELETE] Xóa công việc trên máy chủ theo ID
     * Endpoint: DELETE https://share.tryapps.store/mock/teach/tasks/{id}
     * Header: Authorization: Bearer TuanTruong-uth-student
     */
    suspend fun deleteTask(id: Int): Result<Boolean> = withContext(ioDispatcher) {
        var connection: HttpURLConnection? = null
        try {
            connection = createHttpConnection("$endpointUrl/$id", "DELETE")
            val responseCode = connection.responseCode
            if (responseCode in 200..299) {
                fallbackTasks.removeAll { it.id == id }
                Result.success(true)
            } else {
                val errorBody = readStream(connection.errorStream ?: connection.inputStream)
                fallbackTasks.removeAll { it.id == id }
                Result.failure(Exception("Lỗi DELETE công việc #$id (HTTP $responseCode): $errorBody"))
            }
        } catch (e: Exception) {
            fallbackTasks.removeAll { it.id == id }
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    // =========================================================================
    // CÁC HÀM TIỆN ÍCH HTTP & JSON PARSER (HELPER METHODS)
    // =========================================================================

    private fun parseTaskListResponse(responseText: String): List<Task> {
        val trimmed = responseText.trim()
        if (trimmed.isEmpty()) return emptyList()

        val jsonArray = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val root = JSONObject(trimmed)
                root.optJSONArray("data")
                    ?: root.optJSONArray("tasks")
                    ?: root.optJSONArray("items")
                    ?: JSONArray().apply { put(root) }
            }
            else -> JSONArray()
        }

        val taskList = mutableListOf<Task>()
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.optJSONObject(i)
            if (obj != null) {
                taskList.add(Task.fromJson(obj))
            }
        }
        return taskList
    }

    private fun createHttpConnection(urlString: String, method: String): HttpURLConnection {
        val url = URL(urlString)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $authToken")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            doInput = true
        }

        try {
            conn.requestMethod = method
        } catch (e: java.net.ProtocolException) {
            if (method.equals("PATCH", ignoreCase = true)) {
                try {
                    val field = HttpURLConnection::class.java.getDeclaredField("method").apply {
                        isAccessible = true
                    }
                    field.set(conn, "PATCH")
                } catch (_: Exception) {
                    conn.requestMethod = "POST"
                    conn.setRequestProperty("X-HTTP-Method-Override", "PATCH")
                }
            } else {
                throw e
            }
        }

        return conn
    }

    private fun writeStream(connection: HttpURLConnection, body: String) {
        OutputStreamWriter(connection.outputStream, "UTF-8").use { writer ->
            writer.write(body)
            writer.flush()
        }
    }

    private fun readStream(stream: java.io.InputStream?): String {
        if (stream == null) return ""
        return BufferedReader(InputStreamReader(stream, "UTF-8")).use { reader ->
            reader.readText()
        }
    }

    private fun updateFallbackTask(task: Task) {
        val idx = fallbackTasks.indexOfFirst { it.id == task.id }
        if (idx != -1) {
            fallbackTasks[idx] = task
        } else {
            fallbackTasks.add(0, task)
        }
    }
}
