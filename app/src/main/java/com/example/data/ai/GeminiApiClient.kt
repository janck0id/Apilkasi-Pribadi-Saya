package com.example.data.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

sealed class GeminiResult {
    data class Success(val parsed: AiParsedReply) : GeminiResult()
    data class Error(val userMessage: String, val isMissingKey: Boolean = false) : GeminiResult()
}

class GeminiApiClient(private val context: Context) {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val validModelRegex = Regex("^[a-zA-Z0-9._-]{3,80}$")

    suspend fun sendMessage(
        apiKey: String,
        modelName: String,
        userMessage: String,
        contextSummary: String?,
        recentHistory: List<Pair<String, String>> // (role, text)
    ): GeminiResult = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext GeminiResult.Error(
                userMessage = "API key Gemini belum diisi. Buka Pengaturan untuk menambahkan API key pribadi Anda.",
                isMissingKey = true
            )
        }

        if (!isOnline()) {
            return@withContext GeminiResult.Error(
                userMessage = "Tidak ada koneksi internet. Fitur lain di Asisten Dika tetap bisa dipakai offline."
            )
        }

        val cleanModel = modelName.trim().ifEmpty { "gemini-2.5-flash" }
        if (!validModelRegex.matches(cleanModel)) {
            return@withContext GeminiResult.Error(
                userMessage = "Nama model AI tidak valid. Periksa pengaturan model (misal: gemini-2.5-flash)."
            )
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent"
        val bodyJson = buildRequestBody(userMessage, contextSummary, recentHistory)

        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", cleanKey)
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toRequestBody(jsonMediaType))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext mapHttpError(response.code, cleanModel)
                }
                val text = extractCandidateText(rawBody)
                if (text.isBlank()) {
                    return@withContext GeminiResult.Error(
                        "Gemini tidak mengembalikan teks balasan. Silakan coba ulangi pertanyaan."
                    )
                }
                GeminiResult.Success(AiResponseParser.parseAndValidateModelText(text))
            }
        } catch (_: UnknownHostException) {
            GeminiResult.Error("Tidak dapat terhubung ke internet. Periksa jaringan Wi-Fi atau data seluler.")
        } catch (_: SocketTimeoutException) {
            GeminiResult.Error("Koneksi ke Gemini terlalu lama. Silakan coba beberapa saat lagi.")
        } catch (_: IOException) {
            GeminiResult.Error("Gangguan jaringan saat menghubungi Gemini. Coba lagi saat koneksi stabil.")
        } catch (_: Exception) {
            GeminiResult.Error("Terjadi kendala saat memproses balasan AI. Silakan coba lagi.")
        }
    }

    private fun buildRequestBody(
        userMessage: String,
        contextSummary: String?,
        recentHistory: List<Pair<String, String>>
    ): String {
        val systemInstructionText = buildString {
            appendLine("Kamu adalah Asisten Dika, asisten pribadi santai, ramah, dan praktis berbahasa Indonesia.")
            appendLine("Aturan penting:")
            appendLine("1. Jawab ringkas, santai, dan jelas dalam bahasa Indonesia.")
            appendLine("2. Untuk saran hidup sehat/makan: berikan ide Indonesia yang murah, wajar, dan seimbang. Jangan memberi diagnosis medis dan jangan menyarankan diet ekstrem. Jika ada keluhan kesehatan, sarankan berkonsultasi ke dokter.")
            appendLine("3. Jika pengguna menyebut catatan transaksi (contoh: 'makan siang 20 ribu'), susun usulan action transaction (amount bulat Rupiah, category salah satu dari: Makan, Transport, Belanja, Tagihan, Kesehatan, Hiburan, Lainnya).")
            appendLine("4. Jika pengguna meminta menyusun jadwal atau menambah kegiatan/tugas, sertakan usulan action schedule atau task yang realistis.")
            appendLine("5. Semua keluaran HARUS berupa JSON valid dengan format persis:")
            appendLine("""{"reply":"teks jawaban santai","actions":[{"type":"transaction","transactionType":"EXPENSE","amount":20000,"category":"Makan","note":"Makan siang","date":"YYYY-MM-DD"},{"type":"schedule","name":"Belajar","time":"19:00","date":"YYYY-MM-DD","repeat":"ONCE"},{"type":"task","title":"Kerjakan laporan","priority":"HIGH","deadline":"YYYY-MM-DD"}]}""")
            appendLine("6. Jika tidak ada usulan catatan/jadwal/tugas, isi actions dengan array kosong [].")
            appendLine("7. Nilai priority hanya HIGH, MEDIUM, atau LOW. Nilai repeat hanya ONCE atau DAILY. Nilai transactionType hanya EXPENSE atau INCOME.")
        }

        val root = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemInstructionText))
                )
            )

            val contents = JSONArray()
            recentHistory.takeLast(8).forEach { (role, text) ->
                contents.put(
                    JSONObject()
                        .put("role", if (role == "USER") "user" else "model")
                        .put("parts", JSONArray().put(JSONObject().put("text", text.take(1500))))
                )
            }

            val finalPrompt = if (!contextSummary.isNullOrBlank()) {
                "Konteks singkat hari ini:\n$contextSummary\n\nPesan pengguna:\n$userMessage"
            } else {
                userMessage
            }

            contents.put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", finalPrompt)))
            )
            put("contents", contents)

            put(
                "generationConfig",
                JSONObject()
                    .put("responseMimeType", "application/json")
                    .put("temperature", 0.5)
            )
        }
        return root.toString()
    }

    private fun extractCandidateText(rawBody: String): String {
        return runCatching {
            val obj = JSONObject(rawBody)
            val candidates = obj.optJSONArray("candidates") ?: return ""
            if (candidates.length() == 0) return ""
            val content = candidates.getJSONObject(0).optJSONObject("content") ?: return ""
            val parts = content.optJSONArray("parts") ?: return ""
            buildString {
                for (i in 0 until parts.length()) {
                    val text = parts.optJSONObject(i)?.optString("text", "").orEmpty()
                    append(text)
                }
            }
        }.getOrDefault("")
    }

    private fun mapHttpError(statusCode: Int, modelName: String): GeminiResult.Error {
        val message = when (statusCode) {
            400 -> "Permintaan ditolak (kode 400). Periksa kembali API key Gemini atau nama model ($modelName)."
            401, 403 -> "API key Gemini tidak valid atau tidak memiliki izin. Silakan periksa di Pengaturan."
            404 -> "Model '$modelName' tidak ditemukan. Ganti nama model di Pengaturan (misal: gemini-2.5-flash)."
            429 -> "Batas pemakaian gratis Gemini sedang habis. Tunggu sebentar atau coba lagi besok."
            in 500..599 -> "Server Gemini sedang sibuk ($statusCode). Coba beberapa saat lagi."
            else -> "Gagal menghubungi Gemini (kode $statusCode). Coba beberapa saat lagi."
        }
        return GeminiResult.Error(userMessage = message)
    }

    private fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
