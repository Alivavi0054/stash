package dev.ali.stash.ai

import android.content.Context
import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.fold
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Runs the local .litertlm model. One single-thread dispatcher owns the engine (LiteRT-LM requirement).
 * Every call starts a fresh conversation: no chat history is needed.
 */
class LiteRtAssistant(
    private val context: Context,
    private val modelFile: File = File(context.filesDir, MODEL_FILE),
) : Assistant {
    private val dispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private var engine: Engine? = null
    private var gpuFailed = false

    override val isReady: Boolean get() = modelFile.exists()

    override suspend fun suggestCategory(merchant: String, categoryNames: List<String>): String? =
        ask(Templates.categoryPrompt(merchant, categoryNames))

    override suspend fun phrase(prompt: String): String? = ask(prompt)

    private suspend fun ask(prompt: String): String? = withContext(dispatcher) {
        if (!isReady) return@withContext null
        try {
            val e = engineOrNull() ?: return@withContext null
            e.createConversation().use { conv ->
                withTimeoutOrNull(TIMEOUT_MS) {
                    conv.sendMessageAsync(prompt).fold(StringBuilder()) { acc, m -> acc.append(m.toString()) }.toString().trim()
                }.also { if (it == null) conv.cancelProcess() }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "model call failed", e)
            if (!gpuFailed) {
                gpuFailed = true // next call retries on the CPU
                closeEngine()
            }
            null
        }
    }

    private fun engineOrNull(): Engine? {
        engine?.let { return it }
        val backends = if (gpuFailed) listOf(Backend.CPU()) else listOf(Backend.GPU(), Backend.CPU())
        for (b in backends) {
            try {
                val e = Engine(EngineConfig(modelPath = modelFile.absolutePath, backend = b, cacheDir = context.cacheDir.path))
                e.initialize()
                engine = e
                return e
            } catch (ex: Exception) {
                Log.w(TAG, "engine init failed on $b", ex)
                gpuFailed = true
            }
        }
        return null
    }

    private fun closeEngine() {
        runCatching { engine?.close() }
        engine = null
    }

    /** Frees the model's memory; the next call loads it again. */
    suspend fun close() = withContext(dispatcher) { closeEngine() }

    companion object {
        const val MODEL_FILE = "model.litertlm"
        private const val TIMEOUT_MS = 8_000L
        private const val TAG = "StashAi"
    }
}
