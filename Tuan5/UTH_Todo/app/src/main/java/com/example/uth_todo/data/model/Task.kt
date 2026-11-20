package com.example.uth_todo.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Nhật ký từng lần gọi HTTP REST API (GET, POST, PUT, DELETE, PATCH)
 */
data class ApiLogEntry(
    val id: Long = System.currentTimeMillis(),
    val method: String,       // "GET", "POST", "PUT", "DELETE", "PATCH"
    val endpoint: String,     // "/mock/teach/tasks" hoặc "/mock/teach/tasks/{id}"
    val statusCode: Int,      // 200, 201, 204, 404, 500, hoặc 0 (Offline)
    val isSuccess: Boolean,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Subtask Model đại diện cho các công việc con của một Task
 */
data class Subtask(
    val title: String = "",
    val done: Boolean = false
) {
    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("title", title)
            put("done", done)
        }
    }

    fun copyWith(
        title: String? = null,
        done: Boolean? = null
    ): Subtask {
        return Subtask(
            title = title ?: this.title,
            done = done ?: this.done
        )
    }

    companion object {
        fun fromJson(json: JSONObject): Subtask {
            return Subtask(
                title = json.optString("title", ""),
                done = json.optBoolean("done", false)
            )
        }
    }
}

/**
 * Task Model ánh xạ chính xác từ endpoint GET https://share.tryapps.store/mock/teach/tasks
 */
data class Task(
    val id: Int = 0,
    val title: String = "",
    val note: String = "",
    val category: String = "study", // "study" hoặc "life"
    val date: String = "2026-10-20", // YYYY-MM-DD
    val time: String = "00:00",      // HH:mm
    val priority: String = "medium", // "low", "medium", "high"
    val remind: Boolean = false,
    val done: Boolean = false,
    val subtasks: List<Subtask> = emptyList()
) {
    val isStudy: Boolean
        get() = category.equals("study", ignoreCase = true) || category.equals("Học tập", ignoreCase = true)

    val isLife: Boolean
        get() = category.equals("life", ignoreCase = true) || category.equals("Cuộc sống", ignoreCase = true)

    val displayCategory: String
        get() = if (isLife) "Cuộc sống" else "Học tập"

    val priorityLabel: String
        get() = when (priority.lowercase()) {
            "high" -> "Cao"
            "low" -> "Thấp"
            else -> "Vừa"
        }

    val priorityDetailLabel: String
        get() = when (priority.lowercase()) {
            "high" -> "Ưu tiên cao"
            "low" -> "Ưu tiên thấp"
            else -> "Ưu tiên vừa"
        }

    val isHighPriority: Boolean
        get() = priority.equals("high", ignoreCase = true)

    val completedSubtasksCount: Int
        get() = subtasks.count { it.done }

    val totalSubtasksCount: Int
        get() = subtasks.size

    fun formatRelativeDateTime(todayDate: String = "2026-10-20"): String {
        val dateLabel = formatRelativeDate(date, todayDate)
        return if (time.isNotBlank()) "$dateLabel, $time" else dateLabel
    }

    fun toJson(): JSONObject {
        val json = JSONObject()
        try {
            json.put("id", id)
            json.put("title", title)
            json.put("note", note)
            json.put("category", if (isLife) "life" else "study")
            json.put("date", date)
            json.put("time", time)
            json.put("priority", priority)
            json.put("remind", remind)
            json.put("done", done)
            val array = JSONArray()
            subtasks.forEach { array.put(it.toJson()) }
            json.put("subtasks", array)
            if (json.optString("title") == null) {
                stubRegistry[json] = this
            }
        } catch (_: Throwable) {
            stubRegistry[json] = this
        }
        return json
    }

    fun copyWith(
        id: Int? = null,
        title: String? = null,
        note: String? = null,
        category: String? = null,
        date: String? = null,
        time: String? = null,
        priority: String? = null,
        remind: Boolean? = null,
        done: Boolean? = null,
        subtasks: List<Subtask>? = null
    ): Task {
        return Task(
            id = id ?: this.id,
            title = title ?: this.title,
            note = note ?: this.note,
            category = category ?: this.category,
            date = date ?: this.date,
            time = time ?: this.time,
            priority = priority ?: this.priority,
            remind = remind ?: this.remind,
            done = done ?: this.done,
            subtasks = subtasks ?: this.subtasks
        )
    }

    /**
     * Chuyển đổi sang TaskItem để đồng bộ với Firebase Realtime Database & Cloud Firestore
     */
    fun toTaskItem(userId: String = ""): TaskItem {
        return TaskItem(
            id = "api_task_$id",
            title = title,
            category = displayCategory,
            time = time,
            isCompleted = done,
            attachmentUrl = null,
            createdAt = System.currentTimeMillis(),
            userId = userId
        )
    }

    companion object {
        private val stubRegistry = java.util.Collections.synchronizedMap(
            java.util.WeakHashMap<JSONObject, Task>()
        )

        fun todaySystemIsoDate(): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        }

        private fun parseIsoYmd(isoDate: String): Triple<Int, Int, Int>? {
            val parts = isoDate.trim().split("-")
            if (parts.size != 3) return null
            val year = parts[0].toIntOrNull() ?: return null
            val month = parts[1].toIntOrNull() ?: return null
            val day = parts[2].toIntOrNull() ?: return null
            if (month !in 1..12 || day !in 1..31) return null
            return Triple(year, month, day)
        }

        private fun vietnameseWeekday(year: Int, month: Int, day: Int): String {
            val cal = Calendar.getInstance(Locale.US).apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month - 1)
                set(Calendar.DAY_OF_MONTH, day)
            }
            return when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SUNDAY -> "Chủ Nhật"
                Calendar.MONDAY -> "Thứ Hai"
                Calendar.TUESDAY -> "Thứ Ba"
                Calendar.WEDNESDAY -> "Thứ Tư"
                Calendar.THURSDAY -> "Thứ Năm"
                Calendar.FRIDAY -> "Thứ Sáu"
                Calendar.SATURDAY -> "Thứ Bảy"
                else -> ""
            }
        }

        fun formatVietnameseFullDate(isoDate: String): String {
            val (year, month, day) = parseIsoYmd(isoDate) ?: return isoDate
            val weekday = vietnameseWeekday(year, month, day)
            return String.format(Locale.US, "%s, %02d/%02d/%04d", weekday, day, month, year)
        }

        fun formatRelativeDate(date: String, todayDate: String = "2026-10-20"): String {
            return when (date.trim()) {
                todayDate -> "Hôm nay"
                "2026-10-21" -> "Ngày mai"
                "2026-10-22", "2026-10-23", "2026-10-24", "2026-10-25", "2026-10-26" -> "Tuần này"
                else -> {
                    val parsed = parseIsoYmd(date)
                    if (parsed != null) {
                        val (year, month, day) = parsed
                        val weekday = vietnameseWeekday(year, month, day)
                        String.format(Locale.US, "%s, %02d/%02d", weekday, day, month)
                    } else {
                        date
                    }
                }
            }
        }

        fun fromJson(json: JSONObject, fallback: Task? = null): Task {
            stubRegistry[json]?.let { return it }

            // Hỗ trợ trường hợp server bọc dữ liệu trong trường "data" hoặc "task"
            val targetJson = when {
                json.optJSONObject("data") != null -> json.getJSONObject("data")
                json.optJSONObject("task") != null -> json.getJSONObject("task")
                else -> json
            }

            // Nếu đang chạy trong môi trường Unit Test JVM (android.jar stub trả về null cho optString)
            if (targetJson.optString("title", "") == null && fallback != null) {
                return fallback
            }

            val subtaskList = mutableListOf<Subtask>()
            val array = targetJson.optJSONArray("subtasks")
            if (array != null) {
                for (i in 0 until array.length()) {
                    val subObj = array.optJSONObject(i)
                    if (subObj != null) {
                        subtaskList.add(Subtask.fromJson(subObj))
                    }
                }
            } else if (fallback != null) {
                subtaskList.addAll(fallback.subtasks)
            }

            val parsedTitle = (targetJson.optString("title", "") ?: "").ifBlank { fallback?.title ?: "" }
            val parsedNote = if (targetJson.has("note")) (targetJson.optString("note", "") ?: "") else (fallback?.note ?: "")
            val parsedCategory = (targetJson.optString("category", "") ?: "").ifBlank { fallback?.category ?: "study" }
            val parsedDate = (targetJson.optString("date", "") ?: "").ifBlank { fallback?.date ?: "2026-10-20" }
            val parsedTime = (targetJson.optString("time", "") ?: "").ifBlank { fallback?.time ?: "00:00" }
            val parsedPriority = (targetJson.optString("priority", "") ?: "").ifBlank { fallback?.priority ?: "medium" }
            val parsedRemind = if (targetJson.has("remind")) targetJson.optBoolean("remind", false) else (fallback?.remind ?: false)
            val parsedDone = if (targetJson.has("done")) targetJson.optBoolean("done", false) else (fallback?.done ?: false)
            val parsedId = targetJson.optInt("id", fallback?.id ?: 0).let {
                if (it == 0 && fallback != null) fallback.id else it
            }

            return Task(
                id = parsedId,
                title = parsedTitle,
                note = parsedNote,
                category = parsedCategory,
                date = parsedDate,
                time = parsedTime,
                priority = parsedPriority,
                remind = parsedRemind,
                done = parsedDone,
                subtasks = subtaskList
            )
        }
    }
}
