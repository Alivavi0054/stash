package dev.ali.stash.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.ImageProvider
import androidx.glance.Image
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.ali.stash.MainActivity
import dev.ali.stash.budget.BudgetEngine
import dev.ali.stash.budget.Pace
import dev.ali.stash.container
import dev.ali.stash.jar.JarCalculator
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest

/** Home-screen widget: money left, daily allowance, laptop progress. Taps open Stash. */
class StashWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val models = models(context)
        val first = models.first()
        // Collected inside the composition so the widget follows the data while its session is alive.
        provideContent {
            val m by models.collectAsState(first)
            Content(m)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun models(context: Context): Flow<WidgetModel> {
        val repo = context.container.repository
        return repo.currentPeriod().flatMapLatest { period ->
            combine(repo.categories(), repo.transactionsIn(period), repo.periodMoneyCents(period), repo.jarEntries(), repo.settings) { cats, txs, money, jarEntries, s ->
                val summary = BudgetEngine.summarize(cats, txs, money)
                val jar = JarCalculator.status(jarEntries, s.goalMinor, s.goalCurrency, s.rateQepikPerUsd, s.monthlySavedQepik)
                WidgetModel.from(summary.leftCents, money, Pace.dailyAllowance(summary.leftCents, repo.today(), period), jar)
            }
        }
    }

    /** Black-and-white like Nothing's widgets: grey card, spaced capital labels, dot-matrix number, white bars. */
    @androidx.compose.runtime.Composable
    private fun Content(m: WidgetModel) {
        val white = ColorProvider(Color(0xFFF2F2F2))
        val grey = ColorProvider(Color(0xFF9A9A9F))
        val track = ColorProvider(Color(0xFF3A3A3C))
        val number = DotMatrix.render(m.bigNumber, dotPx = 9, gapPx = 3, color = 0xFFF2F2F2.toInt())
        Column(
            GlanceModifier.fillMaxSize().cornerRadius(28.dp).background(Color(0xFF1C1C1E)).padding(horizontal = 18.dp, vertical = 16.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Glance columns hold at most 10 children, so the two halves are grouped.
            Column {
                Text(m.caption, style = TextStyle(color = grey, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                Spacer(GlanceModifier.height(8.dp))
                Image(ImageProvider(number), contentDescription = m.bigNumber, modifier = GlanceModifier.height(30.dp))
                Spacer(GlanceModifier.height(10.dp))
                LinearProgressIndicator(progress = m.spentFraction, modifier = GlanceModifier.fillMaxWidth().height(6.dp), color = white, backgroundColor = track)
            }
            Spacer(GlanceModifier.height(12.dp))
            Column {
                Text(m.perDay, style = TextStyle(color = white, fontSize = 13.sp, fontWeight = FontWeight.Medium))
                Spacer(GlanceModifier.height(10.dp))
                Text(m.laptop, style = TextStyle(color = grey, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                Spacer(GlanceModifier.height(6.dp))
                LinearProgressIndicator(progress = m.laptopFraction, modifier = GlanceModifier.fillMaxWidth().height(6.dp), color = white, backgroundColor = track)
            }
        }
    }

    companion object {
        /** Refresh every placed widget; cheap no-op when none is placed. */
        suspend fun refresh(context: Context) = StashWidget().updateAll(context)
    }
}

class StashWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StashWidget()
}
