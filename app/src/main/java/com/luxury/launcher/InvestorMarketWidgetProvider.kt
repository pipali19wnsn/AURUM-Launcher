package com.luxury.launcher

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import kotlin.concurrent.thread
import java.util.Locale

/** AURUM Investor Snapshot. Data is labelled DEMO until a real backend is configured. */
class InvestorMarketWidgetProvider : AppWidgetProvider() {
    companion object { const val ACTION_MARKET_TICK = "com.luxury.launcher.MARKET_TICK" }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_MARKET_TICK) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, InvestorMarketWidgetProvider::class.java))
            ids.forEach { render(context, manager, it, InvestorMarketData.demo()) }
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> render(context, manager, id, InvestorMarketData.demo()) }
        thread {
            val live = InvestorMarketData.fetch() ?: return@thread
            val currentManager = AppWidgetManager.getInstance(context)
            val currentIds = currentManager.getAppWidgetIds(ComponentName(context, InvestorMarketWidgetProvider::class.java))
            currentIds.forEach { render(context, currentManager, it, live) }
        }
    }

    private fun render(context: Context, manager: AppWidgetManager, id: Int, data: InvestorMarketData.Snapshot) {
        val views = RemoteViews(context.packageName, R.layout.widget_investor_market)
        val streamPrefs = context.getSharedPreferences("aurum_market_stream", Context.MODE_PRIVATE)
        val liveConnected = streamPrefs.getBoolean("connected", false)
        val liveSymbol = streamPrefs.getString("last_symbol", "")?.takeIf { it.isNotBlank() }
        val livePrice = streamPrefs.getString("last_price", "")?.toDoubleOrNull()
        views.setTextViewText(R.id.investor_widget_badge, if (liveConnected && liveSymbol != null && livePrice != null) "LIVE TICK" else if (data.isConnected) "FEED CONNECTED" else "DEMO DATA")
        if (liveConnected && liveSymbol != null && livePrice != null) {
            views.setTextViewText(R.id.investor_widget_symbol, liveSymbol)
            views.setTextViewText(R.id.investor_widget_value, String.format(Locale.US, "%,.4f", livePrice))
            views.setTextViewText(R.id.investor_widget_change, "LIVE PRICE")
            views.setTextViewText(R.id.investor_widget_watchlist, "Streaming quote • ${liveSymbol} • more symbols depend on server subscriptions")
        } else {
            views.setTextViewText(R.id.investor_widget_symbol, data.indexSymbol + "  •  DEMO")
            views.setTextViewText(R.id.investor_widget_value, String.format(Locale.US, "%,.2f", data.indexValue))
            val change = (if (data.indexChangePct >= 0) "+" else "") + String.format(Locale.US, "%.2f%%", data.indexChangePct)
            views.setTextViewText(R.id.investor_widget_change, change)
            views.setTextViewText(R.id.investor_widget_watchlist, data.watchlist.take(3).joinToString("   •   ") { "${it.symbol} ${if (it.changePct >= 0) "+" else ""}${String.format(Locale.US, "%.1f", it.changePct)}%" })
        }
        val sparkline = if (liveConnected && liveSymbol != null) {
            val key = "series_" + liveSymbol.replace(Regex("[^A-Za-z0-9]+"), "_")
            val values = streamPrefs.getString(key, "").orEmpty().split(',').mapNotNull { it.toDoubleOrNull() }.takeLast(9)
            val glyphs = listOf('▁', '▂', '▃', '▄', '▅', '▆', '▇', '█')
            if (values.size >= 2) {
                val min = values.minOrNull() ?: 0.0
                val max = values.maxOrNull() ?: min
                val range = (max - min).takeIf { it > 0.0 } ?: 1.0
                values.map { glyphs[(((it - min) / range) * (glyphs.lastIndex)).toInt().coerceIn(0, glyphs.lastIndex)] }.joinToString("")
            } else "Waiting for tick history…"
        } else data.sparkline
        views.setTextViewText(R.id.investor_widget_sparkline, sparkline)
        val liveTicker = streamPrefs.getString("ticker_line", "")?.takeIf { it.isNotBlank() }
        views.setTextViewText(R.id.investor_widget_live_tick, liveTicker ?: "Live tick stream: not connected")
        views.setTextViewText(R.id.investor_widget_asof, if (liveConnected) "STREAM CONNECTED • ${streamPrefs.getString("last_stamp", "")}" else data.asOf.ifBlank { "Open Investor Desk" })
        val intent = Intent(context, InvestorDashboardActivity::class.java)
        val pending = PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.investor_widget_root, pending)
        manager.updateAppWidget(id, views)
    }

}
