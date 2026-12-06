package com.tessera.launcher.data.helper

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

sealed interface AiAnswerResult {
    data class Success(val answer: String, val provider: String = "Groq IA") : AiAnswerResult
    data class Error(val message: String, val needsKey: Boolean = false) : AiAnswerResult
}

/**
 * Motor de inteligência artificial nativo e ultra-rápido.
 * Suporta Groq (100% gratuito, inferência instantânea com Llama 3.3 70B) e Google Gemini.
 */
class AiEngine {

    companion object {
        private const val TAG = "AiEngine"
        private const val GROQ_CHAT_ENDPOINT = "https://api.groq.com/openai/v1/chat/completions"
        private const val GROQ_MODELS_ENDPOINT = "https://api.groq.com/openai/v1/models"
        private const val GEMINI_ENDPOINT_PREFIX = "https://generativelanguage.googleapis.com/v1beta/models/"
        private const val SYSTEM_PROMPT = "Responda de forma extremamente concisa, direta e objetiva em no máximo 2 ou 3 frases em Português do Brasil. Sem introduções vazias ou saudações."

        // Modelos candidatos Gemini ordenados por velocidade, disponibilidade gratuita e compatibilidade
        private val CANDIDATE_GEMINI_MODELS = listOf(
            "gemini-3.5-flash-lite",
            "gemini-3.8-flash",
            "gemini-3.6-flash",
            "gemini-3-flash-preview"
        )

        // Modelos candidatos ordenados por prioridade (inteligência máxima + desempenho em tiers gratuitos)
        private val CANDIDATE_GROQ_MODELS = listOf(
            "llama-3.3-70b-versatile",
            "deepseek-r1-distill-llama-70b",
            "llama-3.1-8b-instant",
            "meta-llama/llama-4-scout-17b-16e-instruct",
            "qwen/qwen3.6-27b",
            "llama-3.2-3b-preview",
            "llama-3.2-1b-preview",
            "llama3-8b-8192"
        )
    }

    private val answerCache = android.util.LruCache<String, String>(60)

    @Volatile
    private var resolvedGroqModel: String? = null

    @Volatile
    private var resolvedGeminiModel: String? = null

    fun resetGroqModel() {
        resolvedGroqModel = null
        resolvedGeminiModel = null
        answerCache.evictAll()
    }

    suspend fun query(
        prompt: String,
        provider: String = "GROQ",
        apiKey: String
    ): AiAnswerResult = withContext(Dispatchers.IO) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank()) {
            return@withContext AiAnswerResult.Error("Pergunta vazia.")
        }

        // Cache em memória
        val cacheKey = "${provider}_${cleanPrompt.lowercase()}"
        val cached = answerCache.get(cacheKey)
        if (cached != null) {
            return@withContext AiAnswerResult.Success(cached, if (provider.equals("GEMINI", true)) "Gemini Flash" else "Groq IA")
        }

        val cleanKey = apiKey.trim().removeSurrounding("\"").removeSurrounding("'")
        if (cleanKey.isBlank()) {
            val providerName = if (provider.equals("GEMINI", true)) "Gemini" else "Groq"
            return@withContext AiAnswerResult.Error(
                message = "Adicione sua chave gratuita do $providerName em Configurações > Busca para ativar respostas inteligentes.",
                needsKey = true
            )
        }

        if (provider.equals("GEMINI", true)) {
            queryGemini(cleanPrompt, cleanKey, cacheKey)
        } else {
            queryGroq(cleanPrompt, cleanKey, cacheKey)
        }
    }

    private fun discoverBestGroqModel(apiKey: String): String? {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(GROQ_MODELS_ENDPOINT)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4000
                readTimeout = 4000
                instanceFollowRedirects = true
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode in 200..299) {
                val text = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val root = JSONObject(text)
                val data = root.optJSONArray("data")
                if (data != null && data.length() > 0) {
                    val availableIds = mutableSetOf<String>()
                    for (i in 0 until data.length()) {
                        val item = data.optJSONObject(i)
                        val id = item?.optString("id")
                        if (!id.isNullOrBlank()) availableIds.add(id)
                    }
                    // Escolhe o melhor candidato presente na conta
                    for (candidate in CANDIDATE_GROQ_MODELS) {
                        if (availableIds.contains(candidate)) {
                            Log.i(TAG, "Modelo Groq selecionado dinamicamente: $candidate")
                            return candidate
                        }
                    }
                    // Se nenhum dos candidatos exatos estiver presente, busca qualquer modelo de chat disponível
                    val fallback = availableIds.firstOrNull { id ->
                        val lower = id.lowercase()
                        !lower.contains("whisper") &&
                        !lower.contains("tts") &&
                        !lower.contains("orpheus") &&
                        !lower.contains("guard") &&
                        !lower.contains("embed") &&
                        !lower.contains("moderation")
                    }
                    if (fallback != null) {
                        Log.i(TAG, "Modelo Groq fallback genérico: $fallback")
                        return fallback
                    }
                }
            } else {
                val errStream = connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                Log.w(TAG, "Falha ao listar modelos do Groq (HTTP ${connection.responseCode}): $errStream")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Exceção ao listar modelos do Groq: ${e.message}")
        } finally {
            connection?.disconnect()
        }
        return null
    }

    private sealed interface GroqCallResult {
        data class Success(val answer: String) : GroqCallResult
        data class AuthError(val message: String) : GroqCallResult
        data class ModelUnavailable(val message: String) : GroqCallResult
        data class OtherError(val message: String, val needsKey: Boolean = false) : GroqCallResult
    }

    private fun queryGroq(prompt: String, apiKey: String, cacheKey: String): AiAnswerResult {
        // 1. Resolve dinamicamente se necessário
        if (resolvedGroqModel == null) {
            resolvedGroqModel = discoverBestGroqModel(apiKey)
        }

        // 2. Monta lista de tentativas
        val modelsToTry = LinkedHashSet<String>().apply {
            resolvedGroqModel?.let { add(it) }
            addAll(CANDIDATE_GROQ_MODELS)
        }.toList()

        var lastErrorMessage: String? = null
        var lastNeedsKey = false

        for (model in modelsToTry) {
            val result = executeGroqChat(prompt, apiKey, model)
            when (result) {
                is GroqCallResult.Success -> {
                    resolvedGroqModel = model
                    answerCache.put(cacheKey, result.answer)
                    return AiAnswerResult.Success(result.answer, "Groq IA")
                }
                is GroqCallResult.AuthError -> {
                    resolvedGroqModel = null
                    return AiAnswerResult.Error(result.message, needsKey = true)
                }
                is GroqCallResult.ModelUnavailable -> {
                    Log.w(TAG, "Modelo Groq '$model' indisponível (${result.message}). Tentando próximo modelo...")
                    if (resolvedGroqModel == model) {
                        resolvedGroqModel = null
                    }
                    lastErrorMessage = result.message
                }
                is GroqCallResult.OtherError -> {
                    lastErrorMessage = result.message
                    lastNeedsKey = result.needsKey
                }
            }
        }

        return AiAnswerResult.Error(
            message = lastErrorMessage ?: "Erro de conexão com o Groq.",
            needsKey = lastNeedsKey
        )
    }

    private fun executeGroqChat(prompt: String, apiKey: String, model: String): GroqCallResult {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(GROQ_CHAT_ENDPOINT)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 7000
                readTimeout = 7000
                doOutput = true
                instanceFollowRedirects = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Accept", "application/json")
            }

            val body = JSONObject().apply {
                put("model", model)
                val messages = JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "system")
                        put("content", SYSTEM_PROMPT)
                    })
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                    })
                }
                put("messages", messages)
                put("temperature", 0.5)
                put("max_tokens", 220)
            }

            OutputStreamWriter(connection.outputStream, "UTF-8").use { writer ->
                writer.write(body.toString())
                writer.flush()
            }

            val responseCode = connection.responseCode
            if (responseCode in 200..299) {
                val responseText = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val rootJson = JSONObject(responseText)
                val choices = rootJson.optJSONArray("choices")
                if (choices != null && choices.length() > 0) {
                    val firstChoice = choices.getJSONObject(0)
                    val message = firstChoice.optJSONObject("message")
                    val answerText = message?.optString("content")?.trim()

                    if (!answerText.isNullOrBlank()) {
                        return GroqCallResult.Success(answerText)
                    }
                }
                return GroqCallResult.OtherError("Não foi possível processar a resposta do Groq.")
            } else {
                val errorStream = connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                Log.w(TAG, "Erro na API Groq ($model, HTTP $responseCode): $errorStream")
                val apiErrorMsg = parseGroqErrorMessage(errorStream)

                val isAuthError = responseCode == 401 || responseCode == 403
                if (isAuthError) {
                    return GroqCallResult.AuthError(
                        apiErrorMsg ?: "Chave de API do Groq inválida ou não autorizada."
                    )
                }

                val isModelIssue = responseCode == 404 ||
                    (apiErrorMsg != null && (
                        apiErrorMsg.contains("model", ignoreCase = true) ||
                        apiErrorMsg.contains("decommissioned", ignoreCase = true) ||
                        apiErrorMsg.contains("not found", ignoreCase = true)
                    ))

                if (isModelIssue) {
                    return GroqCallResult.ModelUnavailable(
                        apiErrorMsg ?: "Modelo $model não encontrado (HTTP 404)"
                    )
                }

                if (responseCode == 429) {
                    return GroqCallResult.OtherError("Limite de requisições do Groq atingido. Tente novamente em instantes.")
                }

                return GroqCallResult.OtherError(
                    apiErrorMsg ?: "Erro de conexão com o Groq (HTTP $responseCode)."
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Falha ao consultar Groq com modelo $model: ${e.message}", e)
            return GroqCallResult.OtherError("Falha de rede ao consultar o Groq: ${e.localizedMessage ?: "Tempo esgotado"}")
        } finally {
            connection?.disconnect()
        }
    }

    private fun parseGroqErrorMessage(errorJson: String?): String? {
        if (errorJson.isNullOrBlank()) return null
        return try {
            val root = JSONObject(errorJson)
            val err = root.optJSONObject("error")
            err?.optString("message")?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseGeminiErrorMessage(errorJson: String?): String? {
        if (errorJson.isNullOrBlank()) return null
        return try {
            val root = JSONObject(errorJson)
            val err = root.optJSONObject("error")
            err?.optString("message")?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private sealed interface GeminiCallResult {
        data class Success(val answer: String) : GeminiCallResult
        data class AuthError(val message: String) : GeminiCallResult
        data class ModelUnavailable(val message: String) : GeminiCallResult
        data class GroundingUnsupported(val message: String) : GeminiCallResult
        data class OtherError(val message: String, val needsKey: Boolean = false) : GeminiCallResult
    }

    private fun queryGemini(prompt: String, apiKey: String, cacheKey: String): AiAnswerResult {
        val modelsToTry = LinkedHashSet<String>().apply {
            resolvedGeminiModel?.let { add(it) }
            addAll(CANDIDATE_GEMINI_MODELS)
        }.toList()

        var lastErrorMessage: String? = null
        var lastNeedsKey = false

        for (model in modelsToTry) {
            var result = executeGeminiGenerate(
                prompt = prompt,
                apiKey = apiKey,
                model = model,
                includeGoogleSearch = true
            )

            if (result is GeminiCallResult.GroundingUnsupported) {
                Log.i(TAG, "Google Search grounding indisponível para '$model' (${result.message}); repetindo sem ferramenta de busca.")
                result = executeGeminiGenerate(
                    prompt = prompt,
                    apiKey = apiKey,
                    model = model,
                    includeGoogleSearch = false
                )
            }

            when (result) {
                is GeminiCallResult.Success -> {
                    resolvedGeminiModel = model
                    answerCache.put(cacheKey, result.answer)
                    return AiAnswerResult.Success(result.answer, "Gemini Flash")
                }
                is GeminiCallResult.AuthError -> {
                    resolvedGeminiModel = null
                    return AiAnswerResult.Error(result.message, needsKey = true)
                }
                is GeminiCallResult.ModelUnavailable -> {
                    Log.w(TAG, "Modelo Gemini '$model' indisponível (${result.message}). Tentando próximo modelo...")
                    if (resolvedGeminiModel == model) {
                        resolvedGeminiModel = null
                    }
                    lastErrorMessage = result.message
                }
                is GeminiCallResult.GroundingUnsupported -> {
                    lastErrorMessage = result.message
                }
                is GeminiCallResult.OtherError -> {
                    lastErrorMessage = result.message
                    lastNeedsKey = result.needsKey
                }
            }
        }

        return AiAnswerResult.Error(
            message = lastErrorMessage ?: "Erro de conexão com o Gemini.",
            needsKey = lastNeedsKey
        )
    }

    private fun executeGeminiGenerate(
        prompt: String,
        apiKey: String,
        model: String,
        includeGoogleSearch: Boolean
    ): GeminiCallResult {
        var connection: HttpURLConnection? = null
        try {
            val url = URL("${GEMINI_ENDPOINT_PREFIX}${model}:generateContent")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 7000
                readTimeout = 7000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("x-goog-api-key", apiKey.trim())
            }

            val fullPrompt = "$SYSTEM_PROMPT\n\nPergunta: $prompt"

            val body = JSONObject().apply {
                val contents = JSONArray().apply {
                    val contentObj = JSONObject().apply {
                        val parts = JSONArray().apply {
                            val partObj = JSONObject().apply {
                                put("text", fullPrompt)
                            }
                            put(partObj)
                        }
                        put("parts", parts)
                    }
                    put(contentObj)
                }
                put("contents", contents)
                if (includeGoogleSearch) {
                    put("tools", JSONArray().apply {
                        put(JSONObject().apply {
                            put("googleSearch", JSONObject())
                        })
                    })
                }
            }

            OutputStreamWriter(connection.outputStream, "UTF-8").use { writer ->
                writer.write(body.toString())
                writer.flush()
            }

            val responseCode = connection.responseCode
            if (responseCode in 200..299) {
                val responseText = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val rootJson = JSONObject(responseText)
                val candidates = rootJson.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val content = firstCandidate.optJSONObject("content")
                    val parts = content?.optJSONArray("parts")
                    val answerText = extractGeminiAnswerText(parts)

                    if (!answerText.isNullOrBlank()) {
                        return GeminiCallResult.Success(answerText)
                    }
                }
                return GeminiCallResult.OtherError("Não foi possível processar a resposta do Gemini.")
            } else {
                val errorStream = connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                Log.w(TAG, "Erro na API Gemini ($model, HTTP $responseCode): $errorStream")
                val apiErrorMsg = parseGeminiErrorMessage(errorStream)
                val lowerMsg = apiErrorMsg?.lowercase().orEmpty()

                val isModelIssue = responseCode == 404 ||
                    lowerMsg.contains("no longer available") ||
                    lowerMsg.contains("not found") ||
                    lowerMsg.contains("is not supported for generatecontent") ||
                    lowerMsg.contains("deprecated")
                if (isModelIssue) {
                    return GeminiCallResult.ModelUnavailable(
                        apiErrorMsg ?: "Modelo $model indisponível (HTTP $responseCode)."
                    )
                }

                val isKeyAuthFailure = lowerMsg.contains("api key") ||
                    lowerMsg.contains("api_key") ||
                    lowerMsg.contains("permission_denied") ||
                    lowerMsg.contains("unauthenticated") ||
                    responseCode == 401

                if (includeGoogleSearch && !isKeyAuthFailure && (responseCode == 400 || responseCode == 403)) {
                    return GeminiCallResult.GroundingUnsupported(
                        apiErrorMsg ?: "Busca integrada indisponível no plano atual."
                    )
                }

                if (responseCode == 400 || responseCode == 403 || isKeyAuthFailure) {
                    return GeminiCallResult.AuthError(
                        apiErrorMsg ?: "Chave de API do Gemini inválida ou sem permissão."
                    )
                }

                if (responseCode == 429) {
                    return GeminiCallResult.OtherError(
                        "Limite de requisições do Gemini atingido. Tente novamente em instantes."
                    )
                }

                return GeminiCallResult.OtherError(
                    apiErrorMsg ?: "Erro de conexão com o Gemini (HTTP $responseCode)."
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Falha ao consultar Gemini ($model): ${e.message}", e)
            return GeminiCallResult.OtherError("Falha de rede ao consultar o Gemini: ${e.localizedMessage ?: "Tempo esgotado"}")
        } finally {
            connection?.disconnect()
        }
    }

    private fun extractGeminiAnswerText(parts: JSONArray?): String? {
        if (parts == null || parts.length() == 0) return null
        var fallbackText: String? = null
        for (i in 0 until parts.length()) {
            val part = parts.optJSONObject(i) ?: continue
            val text = part.optString("text").trim()
            if (text.isNotBlank()) {
                if (!part.optBoolean("thought", false)) {
                    return text
                }
                fallbackText = text
            }
        }
        return fallbackText
    }

    suspend fun summarizePost(
        title: String,
        body: String,
        provider: String,
        apiKey: String
    ): String = withContext(Dispatchers.IO) {
        val textToSummarize = "$title\n$body".trim()
        if (textToSummarize.length < 50) return@withContext "Resumo: Conteúdo breve."
        if (apiKey.isBlank()) {
            return@withContext "IA: ${title.ifBlank { body.take(60) }}..."
        }

        val prompt = "Resuma o seguinte post em uma única frase ultra concisa em português:\n\n$textToSummarize"
        val result = query(prompt, provider, apiKey)
        if (result is AiAnswerResult.Success) {
            result.answer
        } else {
            "IA: ${title.ifBlank { body.take(60) }}"
        }
    }
}
