package com.nexus.assistant

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object LocalAiRuntime {
    const val MODEL_NAME = "Qwen3-0.6B.litertlm"
    private const val MODEL_URL = "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B.litertlm"
    private var engine: Engine? = null
    private var conversation: com.google.ai.edge.litertlm.Conversation? = null
    fun modelFile(context: Context) = File(File(context.filesDir, "models").apply { mkdirs() }, MODEL_NAME)
    fun isModelReady(context: Context) = modelFile(context).let { it.exists() && it.length() > 500_000_000L }

    suspend fun download(context: Context, onProgress: (Int) -> Unit) = withContext(Dispatchers.IO) {
        val target = modelFile(context)
        if (isModelReady(context)) { onProgress(100); return@withContext }
        val partial = File(target.parentFile, "$MODEL_NAME.part")
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20000; readTimeout = 60000; instanceFollowRedirects = true
            }
            connection.connect()
            check(connection.responseCode in 200..299) { "Download falhou: HTTP ${connection.responseCode}" }
            val total = connection.contentLengthLong.takeIf { it > 0 } ?: 614_000_000L
            connection.inputStream.use { input ->
                partial.outputStream().buffered().use { output ->
                    val buffer = ByteArray(256 * 1024); var copied = 0L
                    while (true) {
                        val n = input.read(buffer); if (n < 0) break
                        output.write(buffer, 0, n); copied += n
                        onProgress((copied * 100 / total).coerceIn(0, 99).toInt())
                    }
                }
            }
            check(partial.length() > 500_000_000L) { "Modelo incompleto; tente baixar novamente." }
            if (!partial.renameTo(target)) { partial.copyTo(target, overwrite = true); partial.delete() }
            onProgress(100)
        } catch (e: Exception) { partial.delete(); throw e }
        finally { connection?.disconnect() }
    }

    suspend fun answer(context: Context, prompt: String): String = withContext(Dispatchers.IO) {
        check(isModelReady(context)) { "Baixe primeiro o modelo local (aproximadamente 586 MB)." }
        if (engine == null) {
            val created = Engine(EngineConfig(modelPath = modelFile(context).absolutePath,
                backend = Backend.CPU(), cacheDir = context.cacheDir.absolutePath))
            created.initialize(); engine = created; conversation = created.createConversation()
        }
        val result = StringBuilder()
        (conversation ?: error("Motor local indisponível."))
            .sendMessageAsync(prompt).collect { result.append(it.toString()) }
        result.toString().ifBlank { "O modelo local não retornou texto." }
    }

    fun close() {
        try { conversation?.close() } catch (_: Exception) {}
        try { engine?.close() } catch (_: Exception) {}
        conversation = null; engine = null
    }
}
