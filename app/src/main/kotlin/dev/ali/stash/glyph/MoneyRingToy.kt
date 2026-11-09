package dev.ali.stash.glyph

import android.app.Service
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.util.Log
import com.nothing.ketchum.Glyph
import com.nothing.ketchum.GlyphMatrixFrame
import com.nothing.ketchum.GlyphMatrixManager
import com.nothing.ketchum.GlyphMatrixObject
import com.nothing.ketchum.GlyphToy
import dev.ali.stash.budget.BudgetEngine
import dev.ali.stash.budget.Pace
import dev.ali.stash.container
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Glyph Toy "Stash money ring" for the Phone (3) Glyph Matrix (Nothing GDK, personal use under Nothing's licence).
 * Drawn when the toy is selected, then again on every always-on tick (once a minute) and on a long press.
 */
class MoneyRingToy : Service() {
    private var manager: GlyphMatrixManager? = null
    private var scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val handler = object : Handler(Looper.getMainLooper()) {
        override fun handleMessage(msg: Message) {
            if (msg.what != GlyphToy.MSG_GLYPH_TOY) return super.handleMessage(msg)
            when (msg.data?.getString(GlyphToy.MSG_GLYPH_TOY_DATA)) {
                GlyphToy.EVENT_AOD, GlyphToy.EVENT_CHANGE -> refresh()
            }
        }
    }
    private val messenger = Messenger(handler)

    override fun onBind(intent: Intent?): IBinder {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val gm = GlyphMatrixManager.getInstance(applicationContext)
        manager = gm
        gm.init(object : GlyphMatrixManager.Callback {
            override fun onServiceConnected(name: ComponentName?) {
                gm.register(Glyph.DEVICE_23112)
                refresh()
            }

            override fun onServiceDisconnected(name: ComponentName?) = Unit
        })
        return messenger.binder
    }

    override fun onUnbind(intent: Intent?): Boolean {
        scope.cancel()
        manager?.let { runCatching { it.turnOff() }; runCatching { it.unInit() } }
        manager = null
        return false
    }

    private fun refresh() {
        scope.launch {
            try {
                val repo = applicationContext.container.repository
                val period = repo.currentPeriod().first()
                val money = repo.periodMoneyCents(period).first()
                val summary = BudgetEngine.summarize(repo.categories().first(), repo.transactionsIn(period).first(), money)
                val days = Pace.dailyAllowance(summary.leftCents, repo.today(), period).daysLeft
                val grid = GlyphRing.grid(summary.leftCents, money, days)
                val frame = GlyphMatrixFrame.Builder()
                    .addTop(GlyphMatrixObject.Builder().setImageSource(toBitmap(grid)).setPosition(0, 0).setScale(100).build())
                    .build(applicationContext)
                manager?.setMatrixFrame(frame.render())
            } catch (e: Exception) {
                Log.w("StashGlyph", "could not draw the money ring", e)
            }
        }
    }

    /** Brightness grid → 25x25 greyscale bitmap (the SDK wants a 1:1 image). */
    private fun toBitmap(grid: Array<IntArray>): Bitmap {
        val bmp = Bitmap.createBitmap(GlyphRing.SIZE, GlyphRing.SIZE, Bitmap.Config.ARGB_8888)
        for (y in 0 until GlyphRing.SIZE) for (x in 0 until GlyphRing.SIZE) {
            val v = grid[y][x]
            bmp.setPixel(x, y, Color.argb(255, v, v, v))
        }
        return bmp
    }
}
