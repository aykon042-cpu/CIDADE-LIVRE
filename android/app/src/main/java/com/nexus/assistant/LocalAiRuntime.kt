package com.nexus.assistant

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object LocalAiRuntime {
    const val MODEL_NAME = "Qwen3-0.6B.litertlm"
    private const val MODEL_URL = "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B.litertlm"
    private var engine: Engine? = null
    private var conversation: com.google.ai.edge.litertlm.Conversation? = null
    private val engineMutex = Mutex()
    private val inferenceMutex = Mutex()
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

    suspend fun answer(context: Context, prompt: String): String = withTimeout(180_000L) {
        inferenceMutex.withLock {
            withContext(Dispatchers.IO) {
                check(isModelReady(context)) { "Modelo local não encontrado ou incompleto. Baixe novamente." }
                engineMutex.withLock {
                    if (engine == null || conversation == null) {
                        val created = Engine(EngineConfig(
                            modelPath = modelFile(context).absolutePath,
                            backend = Backend.CPU(),
                            cacheDir = context.cacheDir.absolutePath
                        ))
                        try {
                            created.initialize()
                            engine = created
                            conversation = created.createConversation()
                        } catch (e: Exception) {
                            try { created.close() } catch (_: Exception) {}
                            throw IllegalStateException("Falha ao inicializar Qwen3: ${e.message ?: e.javaClass.simpleName}", e)
                        }
                    }
                }
                val result = StringBuilder()
                try {
                    val activeConversation = conversation ?: error("Conversa local não foi criada.")
                    activeConversation.sendMessageAsync(prompt).collect { chunk ->
                        result.append(chunk.toString())
                    }
                } catch (e: Exception) {
                    throw IllegalStateException("Falha na geração local: ${e.message ?: e.javaClass.simpleName}", e)
                }
                result.toString().trim().ifBlank {
                    "O modelo terminou sem gerar texto. Tente uma pergunta mais curta."
                }
            }
        }
    }

    fun close() {
        try { conversation?.close() } catch (_: Exception) {}
        try { engine?.close() } catch (_: Exception) {}
        conversation = null; engine = null
    }
}
