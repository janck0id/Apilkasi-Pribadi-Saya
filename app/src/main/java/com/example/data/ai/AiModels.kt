package com.example.data.ai

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class StoredAiAction(
    val id: String,
    val actionType: String, // TRANSACTION, SCHEDULE, TASK
    val title: String,
    val amountRupiah: Long = 0L,
    val transactionType: String = "EXPENSE", // INCOME or EXPENSE
    val category: String = "LAINNYA",
    val dateEpochDay: Long? = null,
    val timeMinutes: Int? = null,
    val repeatMode: String = "ONCE",
    val priority: String = "MEDIUM",
    val saved: Boolean = false
)

data class ChatMessageUiModel(
    val id: Long,
    val role: String, // USER, ASSISTANT, ERROR
    val text: String,
    val actions: List<StoredAiAction>,
    val createdAtMillis: Long
)

data class AiParsedReply(
    val reply: String,
    val actions: List<StoredAiAction>
)
