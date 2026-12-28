package com.luxury.launcher

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Connects only to the user's own WSS relay. Provider credentials remain on the server.
 * The relay sends: {"event":"price","symbol":"AAPL","price":123.4,"timestampMs":1730000000000}
 */
object InvestorStreamClient {
    const val STREAM_URL = "wss://YOUR-DOMAIN.example/stream"
    private const val PREFS = "aurum_market_stream"

    data class Tick(val symbol: String, val price: Double, val timestampMs: Long, val dayVolume: Double?)

    private val lock = Any()
    private val owners = mutableSetOf<String>()
    private val listeners = mutableMapOf<String, (Tick) -> Unit>()
    private val handler = Handler(Looper.getMainLooper())
    private val client = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    @Volatile private var socket: WebSocket? = null
    @Volatile private var appContext: Context? = null
    private var retryMs = 3000L
    private var retryTask: Runnable? = null

    fun start(context: Context, owner: String, listener: ((Tick) -> Unit)? = null) {
        synchronized(lock) {
            owners.add(owner)
            if (listener != null) listeners[owner] = listener
            appContext = context.applicationContext
            if (socket == null && !STREAM_URL.contains("YOUR-DOMAIN")) connectLocked()
        }
    }

    fun stop(owner: String) {
        synchronized(lock) {
            owners.remove(owner)
            listeners.remove(owner)
            if (owners.isEmpty()) {
                retryTask?.let { handler.removeCallbacks(it) }
                retryTask = null
                socket?.close(1000, "No visible AURUM surfaces")
                socket = null
                appContext = null
            }
        }
    }

    private fun connectLocked() {
        if (owners.isEmpty() || socket != null || STREAM_URL.contains("YOUR-DOMAIN")) return
        val request = Request.Builder().url(STREAM_URL).build()
        socket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                synchronized(lock) { retryMs = 3000L }
                appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()
                    ?.putBoolean("connected", true)?.apply()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val json = JSONObject(text)
                    if (!json.optString("event").equals("price", true)) return
                    val symbol = json.optString("symbol", "").trim()
                    val price = json.optDouble("price", Double.NaN)
                    if (symbol.isEmpty() || !price.isFinite()) return
                    val tick = Tick(
                        symbol,
                        price,
                        json.optLong("timestampMs", System.currentTimeMillis()),
                        if (json.has("dayVolume")) json.optDouble("dayVolume") else null
                    )
                    val context = appContext ?: return
                    val stamp = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
                        .format(java.util.Date(tick.timestampMs))
                    val marketPrefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    val safeKey = tick.symbol.replace(Regex("[^A-Za-z0-9]+"), "_")
                    val previous = marketPrefs.getString("series_$safeKey", "").orEmpty()
                        .split(',').mapNotNull { it.toDoubleOrNull() }.takeLast(59)
                    val series = (previous + tick.price).takeLast(60)
                    marketPrefs.edit()
                        .putString("last_symbol", tick.symbol)
                        .putString("last_price", tick.price.toString())
                        .putLong("last_timestamp", tick.timestampMs)
                        .putString("last_stamp", stamp)
                        .putBoolean("connected", true)
                        .putString("series_$safeKey", series.joinToString(","))
                        .putString("ticker_line", "${tick.symbol}  ${String.format(java.util.Locale.US, "%,.4f", tick.price)}  •  $stamp")
                        .apply()
                    context.sendBroadcast(Intent(context, InvestorMarketWidgetProvider::class.java).apply {
                        action = InvestorMarketWidgetProvider.ACTION_MARKET_TICK
                    })
                    val callbacks = synchronized(lock) { listeners.values.toList() }
                    callbacks.forEach { callback -> handler.post { callback(tick) } }
                } catch (_: Exception) { }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                markDisconnectedAndRetry(webSocket)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                markDisconnectedAndRetry(webSocket)
            }
        })
    }

    private fun markDisconnectedAndRetry(failed: WebSocket) {
        synchronized(lock) {
            if (socket === failed) socket = null
            appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()
                ?.putBoolean("connected", false)?.apply()
            if (owners.isNotEmpty() && retryTask == null) {
                val delay = retryMs
                retryMs = (retryMs * 2).coerceAtMost(60_000L)
                retryTask = Runnable {
                    synchronized(lock) {
                        retryTask = null
                        connectLocked()
                    }
                }.also { handler.postDelayed(it, delay) }
            }
        }
    }
}
