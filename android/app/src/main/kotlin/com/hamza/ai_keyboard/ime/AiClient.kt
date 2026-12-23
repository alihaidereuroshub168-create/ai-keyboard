package com.hamza.ai_keyboard.ime

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object AiClient {

    // Live backend on Railway (HTTPS).
    private const val BACKEND_URL = "https://ai-keyboard-production-7fe6ebac.up.railway.app/ai/ask"
    private const val APP_TOKEN = "test123"

    // apiKey ab use nahi hoti — key server par hai.
    // Signature waisa hi rakha hai taake KeyboardScreen badalna na pare.
    suspend fun ask(apiKey: String, prompt: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val body = JSONObject().apply {
                    put("prompt", prompt)
                    put("user_id", "hamza")
                }

                val connection =
                    (URL(BACKEND_URL).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 20000
                        readTimeout = 30000
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json")
                        setRequestProperty("x-app-token", APP_TOKEN)
                    }

                connection.outputStream.use { out ->
                    out.write(body.toString().toByteArray(Charsets.UTF_8))
                }

                val code = connection.responseCode
                val stream =
                    if (code in 200..299) connection.inputStream
                    else connection.errorStream
                val responseText = stream?.bufferedReader()?.readText() ?: ""

                if (code !in 200..299) {
                    val detail = try {
                        JSONObject(responseText).optString("detail").trim()
                    } catch (e: Exception) {
                        ""
                    }
                    val message = detail.ifEmpty { "Backend error: $code" }
                    return@withContext Result.failure(Exception(message))
                }

                val text = JSONObject(responseText).optString("reply").trim()
                if (text.isEmpty()) {
                    Result.failure(Exception("AI ne jawab nahi diya, dobara try karo"))
                } else {
                    Result.success(text)
                }
            } catch (e: java.io.IOException) {
                Result.failure(
                    Exception("Backend se rabta nahi hua — internet check karo")
                )
            } catch (e: Exception) {
                Result.failure(Exception(e.message ?: "AI se jawab nahi aya"))
            }
        }
}
