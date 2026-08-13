package com.jarvis.adapters.gemini

import com.jarvis.core.error.JarvisError
import com.jarvis.core.model.ModelRequest
import com.jarvis.core.model.ModelResponse
import com.jarvis.core.model.Outcome
import com.jarvis.core.ports.ModelProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Controlled HTTP REST Adapter for Google Gemini Interactions API using OkHttp and Kotlinx Serialization.
 * Isolated entirely inside com.jarvis.adapters.gemini.
 */
class GeminiRestLlmProvider(
    private val apiKey: String,
    private val modelName: String = "gemini-3.6-flash",
    private val client: OkHttpClient = defaultClient()
) : ModelProvider {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    companion object {
        private fun defaultClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build()
        }
    }

    override suspend fun generateResponse(request: ModelRequest): Outcome<ModelResponse, JarvisError.Provider> =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
                return@withContext Outcome.Failure(
                    JarvisError.Provider.Unauthorized
                )
            }

            val url = "https://generativelanguage.googleapis.com/v1beta/interactions?key=$apiKey"

            val interactionReq = GeminiJsonMapper.mapRequest(request, modelName)
            val jsonBody = json.encodeToString(InteractionRequest.serializer(), interactionReq)

            val httpRequest = Request.Builder()
                .url(url)
                .post(jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            try {
                val response = client.newCall(httpRequest).execute()
                val responseBody = response.body?.string() ?: ""

                if (!response.isSuccessful) {
                    val errorOutcome = parseHttpError(response.code, responseBody)
                    return@withContext errorOutcome
                }

                val interactionResp = try {
                    json.decodeFromString<InteractionResponse>(responseBody)
                } catch (e: Exception) {
                    return@withContext Outcome.Failure(
                        JarvisError.Provider.MalformedResponse("JSON decoding failed: ${e.message}")
                    )
                }

                return@withContext GeminiJsonMapper.mapResponse(interactionResp)

            } catch (e: IOException) {
                return@withContext Outcome.Failure(JarvisError.Provider.NetworkFailure)
            } catch (e: Exception) {
                return@withContext Outcome.Failure(
                    JarvisError.Provider.ApiError(500, e.message ?: "Unknown error")
                )
            }
        }

    private fun parseHttpError(code: Int, body: String): Outcome.Failure<JarvisError.Provider> {
        return when (code) {
            401, 403 -> Outcome.Failure(JarvisError.Provider.Unauthorized)
            429 -> Outcome.Failure(JarvisError.Provider.RateLimited(2000L))
            else -> {
                val parsedMsg = try {
                    val errResp = json.decodeFromString<InteractionResponse>(body)
                    errResp.error?.message ?: "HTTP $code"
                } catch (_: Exception) {
                    "HTTP $code: $body"
                }
                Outcome.Failure(JarvisError.Provider.ApiError(code, parsedMsg))
            }
        }
    }
}

