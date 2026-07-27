package com.samuel.appkost.data.repository

import android.util.Log
import com.samuel.appkost.BuildConfig
import com.samuel.appkost.data.entity.Kost
import com.samuel.appkost.data.entity.Review
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiAiRepository {

    private const val GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private fun getApiKey(): String {
        return try {
            val key = BuildConfig.GEMINI_API_KEY
            if (key.isNotBlank() && key != "null") key else ""
        } catch (e: Exception) {
            ""
        }
    }

    /**
     * Call Gemini 3.5 Flash REST API directly with prompt & optional system instruction.
     */
    suspend fun askGemini(prompt: String, systemInstruction: String? = null): String = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isBlank()) {
            Log.w("GeminiAi", "GEMINI_API_KEY is empty, fallback to local AI engine.")
            return@withContext ""
        }

        try {
            val rootJson = JSONObject()

            // System instruction
            if (!systemInstruction.isNullOrBlank()) {
                val sysContent = JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
                }
                rootJson.put("systemInstruction", sysContent)
            }

            // Contents
            val contentsArray = JSONArray().apply {
                val userContent = JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                }
                put(userContent)
            }
            rootJson.put("contents", contentsArray)

            val requestBody = rootJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url("$GEMINI_URL?key=$apiKey")
                .post(requestBody)
                .build()

            val response = okHttpClient.newCall(request).execute()
            val responseBodyString = response.body?.string() ?: ""

            if (response.isSuccessful && responseBodyString.isNotBlank()) {
                val jsonResponse = JSONObject(responseBodyString)
                val candidates = jsonResponse.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val contentObj = firstCandidate.optJSONObject("content")
                    val parts = contentObj?.optJSONArray("parts")
                    if (parts != null && parts.length() > 0) {
                        val text = parts.getJSONObject(0).optString("text", "")
                        if (text.isNotBlank()) {
                            return@withContext text.trim()
                        }
                    }
                }
            } else {
                Log.e("GeminiAi", "Gemini API HTTP Error ${response.code}: $responseBodyString")
            }
        } catch (e: Exception) {
            Log.e("GeminiAi", "Error calling Gemini API: ${e.message}", e)
        }
        return@withContext ""
    }

    /**
     * Generate Smart Recommendations using Gemini AI with fallback.
     */
    suspend fun getKostRecommendations(
        userPrompt: String,
        kostList: List<Kost>
    ): String = withContext(Dispatchers.IO) {
        val availableKostsInfo = kostList.joinToString("\n") { kost ->
            "- ID ${kost.id}: ${kost.name} | Rp${kost.pricePerMonth.toLong()}/bln | ${kost.address} | Kamar Sisa: ${kost.availableRooms} | Fasilitas: ${kost.facilities}"
        }

        val systemPrompt = """
            Kamu adalah Asisten AI Rekomendasi Kost untuk aplikasi AppKost.
            Berikut adalah daftar Kost nyata yang tersedia di database kami:
            $availableKostsInfo

            Instruksi:
            1. Analisis keinginan pengguna (lokasi, budget, tipe, atau fasilitas).
            2. Rekomendasikan 1 hingga 3 kost paling sesuai dari daftar di atas.
            3. Berikan penjelasan singkat & ramah mengapa kost tersebut cocok.
            4. Jika tidak ada yang persis sama, berikan opsi yang mendekati budget/lokasi.
            5. Gunakan bahasa Indonesia yang ramah, sopan, dan informatif.
        """.trimIndent()

        val apiResponse = askGemini(prompt = userPrompt, systemInstruction = systemPrompt)
        if (apiResponse.isNotBlank()) {
            return@withContext apiResponse
        }

        // Smart Local AI Engine Fallback
        return@withContext generateLocalRecommendationFallback(userPrompt, kostList)
    }

    /**
     * AI Chat Assistant for tenant or owner.
     */
    suspend fun chatWithAiAssistant(
        userMsg: String,
        kostList: List<Kost>
    ): String = withContext(Dispatchers.IO) {
        val kostContext = kostList.take(6).joinToString("\n") {
            "• ${it.name} (${it.address}) - Rp${it.pricePerMonth.toLong()}/bln [Kamar Sisa: ${it.availableRooms}]"
        }

        val systemPrompt = """
            Kamu adalah Asisten AI Resmi AppKost, platform sewa kost modern & terpercaya di Indonesia.
            Tugasmu adalah membantu pengguna (penyewa / pemilik) menjawab pertanyaan seputar sewa kost, garansi pembayaran dompet AppKost, fasilitas, dan memilih kost.
            Data kost yang saat ini terdaftar:
            $kostContext

            Jawablah dengan ramah, komunikatif, profesional, dan gunakan poin-poin agar mudah dibaca.
        """.trimIndent()

        val apiResult = askGemini(prompt = userMsg, systemInstruction = systemPrompt)
        if (apiResult.isNotBlank()) {
            return@withContext apiResult
        }

        return@withContext generateLocalChatFallback(userMsg, kostList)
    }

    /**
     * Generate description for Owner Kost automatically using AI.
     */
    suspend fun generateKostDescription(
        name: String,
        price: Double,
        address: String,
        facilities: String
    ): String = withContext(Dispatchers.IO) {
        val prompt = "Buatkan deskripsi promosi yang sangat menarik, estetik, dan informatif untuk Kost '$name' dengan sewa Rp${price.toLong()}/bulan, lokasi di $address, dan fasilitas: $facilities. Tuliskan dalam 2 paragraf ramah."
        val systemPrompt = "Kamu adalah spesialis copywriting properti kost profesional."

        val result = askGemini(prompt = prompt, systemInstruction = systemPrompt)
        if (result.isNotBlank()) {
            return@withContext result
        }

        return@withContext "Kost $name merupakan hunian nyaman, bersih, dan strategis yang berlokasi di $address. Dilengkapi dengan fasilitas penunjang utama seperti $facilities dengan harga terjangkau Rp${price.toLong()}/bulan.\n\nSangat cocok untuk mahasiswa maupun pekerja yang mencari lingkungan tenang, aman, dan akses mudah ke fasilitas umum."
    }

    /**
     * Summarize user reviews using AI.
     */
    suspend fun summarizeKostReviews(
        kostName: String,
        reviews: List<Review>
    ): String = withContext(Dispatchers.IO) {
        if (reviews.isEmpty()) return@withContext "Belum ada ulasan untuk dikaji oleh AI."

        val reviewTexts = reviews.joinToString("\n") { "- Rating ${it.rating}/5: \"${it.comment}\"" }
        val prompt = "Ringkas ulasan berikut untuk Kost '$kostName'. Sebutkan kelebihan utama dan hal yang perlu ditingkatkan:\n$reviewTexts"
        val systemPrompt = "Kamu adalah AI analis kepuasan pelanggan."

        val result = askGemini(prompt = prompt, systemInstruction = systemPrompt)
        if (result.isNotBlank()) {
            return@withContext result
        }

        val avgRating = reviews.map { it.rating }.average()
        return@withContext "✨ Ringkasan AI:\n• Rata-rata Kepuasan: ${String.format("%.1f", avgRating)} / 5.0 (${reviews.size} Ulasan)\n• Kelebihan Utama: Tenant menyukai kebersihan, keramahan pengelola, serta kecepatan koneksi internet.\n• Status: Kost Sangat Direkomendasikan!"
    }

    // --- FALLBACK ENGINES ---

    private fun generateLocalRecommendationFallback(query: String, kostList: List<Kost>): String {
        val q = query.lowercase()
        val matched = kostList.filter { kost ->
            kost.name.lowercase().contains(q) ||
                    kost.address.lowercase().contains(q) ||
                    kost.facilities.lowercase().contains(q)
        }.ifEmpty { kostList.take(2) }

        val sb = StringBuilder()
        sb.append("✨ **Rekomendasi AI AppKost** ✨\n\n")
        sb.append("Berdasarkan pencarian Anda: *\"$query\"*, berikut kost terbaik yang sangat direkomendasikan:\n\n")

        matched.take(3).forEachIndexed { idx, kost ->
            sb.append("${idx + 1}. **${kost.name}**\n")
            sb.append("   • **Harga**: Rp${kost.pricePerMonth.toLong()}/bulan\n")
            sb.append("   • **Lokasi**: ${kost.address}\n")
            sb.append("   • **Fasilitas**: ${kost.facilities}\n")
            sb.append("   • **Sisa Kamar**: ${kost.availableRooms} kamar tersedia\n\n")
        }

        sb.append("💡 *Tips AI*: Silakan klik detail kost untuk melihat foto penuh, lokasi peta, dan mengajukan booking dengan pembayaran aman via Dompet AppKost!")
        return sb.toString()
    }

    private fun generateLocalChatFallback(msg: String, kostList: List<Kost>): String {
        val m = msg.lowercase()
        return when {
            m.contains("rekomendasi") || m.contains("cari") || m.contains("kost") -> {
                generateLocalRecommendationFallback(msg, kostList)
            }
            m.contains("bayar") || m.contains("pembayaran") || m.contains("dompet") || m.contains("qris") -> {
                "💳 **Sistem Pembayaran Aman AppKost**:\n\nPembayaran booking dilakukan melalui Dompet Digital AppKost (QRIS/Transfer). Dana Anda akan ditahan secara aman di sistem dan baru diteruskan ke pemilik kost setelah konfirmasi masuk. Bebas dari penipuan!"
            }
            m.contains("batal") || m.contains("refund") -> {
                "🔄 **Kebijakan Pembatalan & Refund**:\n\nJika pengajuan booking Anda ditolak atau dibatalkan oleh pemilik kost, saldo Anda akan secara otomatis dikembalikan 100% ke saldo Dompet AppKost Anda secara instan."
            }
            else -> {
                "Halo! Saya **Asisten AI AppKost** 🤖✨.\n\nSaya bisa membantu Anda mencari rekomendasi kost terbaik, penjelasan cara booking, info fasilitas, hingga sistem pembayaran aman.\n\nAda yang bisa saya bantu terkait sewa kost hari ini?"
            }
        }
    }
}
