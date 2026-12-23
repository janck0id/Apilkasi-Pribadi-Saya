package com.example.data.ai

import com.example.data.model.RepeatMode
import com.example.data.model.TaskPriority
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.util.Formatters
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

object AiResponseParser {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val actionsListType = Types.newParameterizedType(List::class.java, StoredAiAction::class.java)
    private val actionsAdapter = moshi.adapter<List<StoredAiAction>>(actionsListType)

    fun serializeActions(actions: List<StoredAiAction>): String {
        return runCatching { actionsAdapter.toJson(actions) }.getOrDefault("[]")
    }

    fun deserializeActions(json: String): List<StoredAiAction> {
        if (json.isBlank()) return emptyList()
        return runCatching { actionsAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
    }

    /**
     * Parses and strictly validates Gemini's JSON payload:
     * { "reply": "...", "actions": [ { "type": "transaction|schedule|task", ... } ] }
     * Falls back safely to plain reply text if the model returned non-JSON prose.
     */
    fun parseAndValidateModelText(rawModelText: String): AiParsedReply {
        val cleaned = stripMarkdownCodeFences(rawModelText.trim())
        if (cleaned.isEmpty()) {
            return AiParsedReply(reply = "Maaf, tidak ada balasan yang bisa dibaca.", actions = emptyList())
        }

        val jsonObj = runCatching { JSONObject(cleaned) }.getOrNull()
        if (jsonObj == null) {
            // Safe plain text fallback without crashing
            return AiParsedReply(reply = cleaned.take(4000), actions = emptyList())
        }

        val reply = jsonObj.optString("reply", "").trim()
            .ifEmpty { "Berikut usulan yang bisa kamu tinjau:" }
            .take(5000)

        val actionsArray = jsonObj.optJSONArray("actions") ?: JSONArray()
        val validatedActions = mutableListOf<StoredAiAction>()

        for (i in 0 until minOf(actionsArray.length(), 10)) {
            val item = actionsArray.optJSONObject(i) ?: continue
            val validated = validateActionObject(item) ?: continue
            validatedActions.add(validated)
        }

        return AiParsedReply(reply = reply, actions = validatedActions)
    }

    private fun validateActionObject(obj: JSONObject): StoredAiAction? {
        val typeRaw = obj.optString("type", "").trim().lowercase(Locale.US)
        val today = Formatters.todayEpochDay()

        return when (typeRaw) {
            "transaction", "transaksi" -> {
                val amount = obj.optLong("amount", -1L).takeIf { it > 0L }
                    ?: obj.optLong("amountRupiah", -1L).takeIf { it > 0L }
                    ?: obj.optDouble("amount", -1.0).toLong().takeIf { it > 0L }
                    ?: return null
                if (amount > 1_000_000_000_000L) return null

                val txTypeRaw = obj.optString("transactionType", obj.optString("direction", "EXPENSE"))
                    .trim().uppercase(Locale.US)
                val txType = when (txTypeRaw) {
                    "INCOME", "PEMASUKAN", "MASUK" -> TransactionType.INCOME.name
                    else -> TransactionType.EXPENSE.name
                }

                val categoryRaw = obj.optString("category", "Lainnya").trim()
                val category = TransactionCategory.fromStored(categoryRaw).name
                val note = obj.optString("note", obj.optString("title", obj.optString("description", "")))
                    .trim().take(120)
                val dateDay = parseIsoDateToEpochDay(obj.optString("date", "")) ?: today

                StoredAiAction(
                    id = UUID.randomUUID().toString(),
                    actionType = "TRANSACTION",
                    title = note.ifEmpty { TransactionCategory.fromStored(category).label },
                    amountRupiah = amount,
                    transactionType = txType,
                    category = category,
                    dateEpochDay = dateDay
                )
            }

            "schedule", "jadwal", "event" -> {
                val name = obj.optString("name", obj.optString("title", "")).trim().take(120)
                if (name.isEmpty()) return null
                val timeStr = obj.optString("time", "").trim()
                val timeMinutes = parseHourMinute(timeStr) ?: return null
                val dateDay = parseIsoDateToEpochDay(obj.optString("date", "")) ?: today
                val repeatRaw = obj.optString("repeat", obj.optString("repeatMode", "ONCE"))
                    .trim().uppercase(Locale.US)
                val repeatMode = when (repeatRaw) {
                    "DAILY", "SETIAP HARI", "HARIAN" -> RepeatMode.DAILY.name
                    else -> RepeatMode.ONCE.name
                }

                StoredAiAction(
                    id = UUID.randomUUID().toString(),
                    actionType = "SCHEDULE",
                    title = name,
                    dateEpochDay = dateDay,
                    timeMinutes = timeMinutes,
                    repeatMode = repeatMode
                )
            }

            "task", "tugas" -> {
                val title = obj.optString("title", obj.optString("name", "")).trim().take(120)
                if (title.isEmpty()) return null
                val priorityRaw = obj.optString("priority", "MEDIUM").trim().uppercase(Locale.US)
                val priority = when (priorityRaw) {
                    "HIGH", "TINGGI" -> TaskPriority.HIGH.name
                    "LOW", "RENDAH" -> TaskPriority.LOW.name
                    else -> TaskPriority.MEDIUM.name
                }
                val deadlineRaw = obj.optString("deadline", obj.optString("date", "")).trim()
                val deadlineDay = if (deadlineRaw.isEmpty() || deadlineRaw.equals("null", ignoreCase = true)) {
                    null
                } else {
                    parseIsoDateToEpochDay(deadlineRaw)
                }

                StoredAiAction(
                    id = UUID.randomUUID().toString(),
                    actionType = "TASK",
                    title = title,
                    dateEpochDay = deadlineDay,
                    priority = priority
                )
            }

            else -> null
        }
    }

    private fun stripMarkdownCodeFences(input: String): String {
        var text = input.trim()
        if (text.startsWith("```")) {
            val firstNewline = text.indexOf('\n')
            if (firstNewline >= 0) {
                text = text.substring(firstNewline + 1)
            }
            if (text.endsWith("```")) {
                text = text.dropLast(3)
            }
        }
        return text.trim()
    }

    private fun parseHourMinute(value: String): Int? {
        val parts = value.replace('.', ':').split(':')
        if (parts.size < 2) return null
        val h = parts[0].trim().toIntOrNull() ?: return null
        val m = parts[1].trim().toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    private fun parseIsoDateToEpochDay(value: String): Long? {
        if (value.isBlank()) return null
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val date = fmt.parse(value.trim()) ?: return null
            val cal = Calendar.getInstance().apply { time = date }
            Formatters.calendarToEpochDay(cal)
        }.getOrNull()
    }
}
