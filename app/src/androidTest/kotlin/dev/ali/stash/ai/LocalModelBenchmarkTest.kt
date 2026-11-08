package dev.ali.stash.ai

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Manual check for Task 11 Step 6: median latency of a category suggestion. Skipped when no model is installed. */
@RunWith(AndroidJUnit4::class)
class LocalModelBenchmarkTest {
    @Test fun medianCategoryLatency() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val model = File(context.filesDir, LiteRtAssistant.MODEL_FILE)
        assumeTrue("no model installed", model.exists())
        val ai = LiteRtAssistant(context, model)
        val names = listOf("Food", "Games", "Transport", "Other")
        ai.suggestCategory("Warmup", names)
        val times = (1..5).map {
            val t0 = System.nanoTime()
            val answer = ai.suggestCategory(listOf("Bolt", "Steam", "Starbucks", "Target", "Uber")[it - 1], names)
            ((System.nanoTime() - t0) / 1_000_000).also { ms -> Log.i("StashAiBench", "answer=$answer ms=$ms") }
        }.sorted()
        Log.i("StashAiBench", "median_ms=${times[2]}")
        ai.close()
    }
}
