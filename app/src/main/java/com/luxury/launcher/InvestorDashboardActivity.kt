package com.luxury.launcher

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import java.text.NumberFormat
import java.util.Locale
import kotlin.concurrent.thread

class InvestorDashboardActivity : Activity() {
    private val bg = Color.rgb(7, 16, 14)
    private val panel = Color.rgb(17, 34, 29)
    private val emerald = Color.rgb(68, 220, 157)
    private val red = Color.rgb(255, 111, 119)
    private val white = Color.rgb(239, 248, 243)
    private val muted = Color.rgb(145, 171, 158)
    private lateinit var content: LinearLayout
    private lateinit var status: TextView
    private var liveTickView: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(18, 24, 18, 14); setBackgroundColor(bg) }
        root.addView(TextView(this).apply { text = "A U R U M   /   PRIVATE MARKETS"; textSize = 9f; letterSpacing = .18f; setTextColor(emerald); typeface = Typeface.DEFAULT_BOLD })
        root.addView(TextView(this).apply { text = "Investor Desk"; textSize = 28f; setTextColor(white); typeface = Typeface.DEFAULT_BOLD; setPadding(0, 5, 0, 3) })
        status = TextView(this).apply { text = "Market intelligence at a glance"; textSize = 10f; setTextColor(muted); setPadding(0, 0, 0, 12) }
        root.addView(status)
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply { text = "DATA IS INFORMATION, NOT A GUARANTEE OF PERFORMANCE"; textSize = 8f; gravity = Gravity.CENTER; setTextColor(muted) }, LinearLayout.LayoutParams(-1, 28))
        setContentView(root)
        render(InvestorMarketData.demo())
        refreshFromApi()
    }

    override fun onResume() {
        super.onResume()
        InvestorStreamClient.start(this, "dashboard") { tick ->
            val time = java.text.SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(java.util.Date(tick.timestampMs))
            status.text = "LIVE STREAM  •  last tick $time"
            liveTickView?.text = "${tick.symbol}   ${String.format(Locale.US, "%,.4f", tick.price)}   •   $time"
        }
    }

    override fun onPause() {
        InvestorStreamClient.stop("dashboard")
        super.onPause()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun card() = GradientDrawable().apply { setColor(panel); cornerRadius = dp(19).toFloat(); setStroke(dp(1), 0x3352A985) }
    private fun money(v: Double) = NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(v)
    private fun pct(v: Double) = (if (v >= 0) "+" else "") + String.format(Locale.US, "%.2f%%", v)

    private fun render(data: InvestorMarketData.Snapshot) {
        content.removeAllViews()
        liveTickView = null
        val hero = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(17), dp(16), dp(17), dp(16)); background = card() }
        val heroTop = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        heroTop.addView(TextView(this).apply { text = "${data.indexSymbol}  /  ${data.indexName}"; textSize = 11f; setTextColor(muted) }, LinearLayout.LayoutParams(0, -2, 1f))
        heroTop.addView(TextView(this).apply {
            text = if (data.isConnected) "FEED CONNECTED" else "DEMO DATA"; textSize = 8f; setTextColor(if (data.isConnected) emerald else Color.rgb(255, 197, 104))
        })
        hero.addView(heroTop)
        hero.addView(TextView(this).apply { text = String.format(Locale.US, "%,.2f", data.indexValue); textSize = 31f; setTextColor(white); typeface = Typeface.DEFAULT_BOLD; setPadding(0, dp(8), 0, 0) })
        hero.addView(TextView(this).apply { text = "${pct(data.indexChangePct)}   •   ${data.marketStatus}"; textSize = 12f; setTextColor(if (data.indexChangePct >= 0) emerald else red); setPadding(0, dp(4), 0, 0) })
        hero.addView(TextView(this).apply { text = "AS OF  ${data.asOf.ifBlank { "TIME NOT PROVIDED" }}"; textSize = 8f; setTextColor(muted); setPadding(0, dp(9), 0, 0) })
        content.addView(hero, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        val streamCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = card()
        }
        streamCard.addView(TextView(this).apply {
            text = "REAL-TIME TICK STREAM"
            textSize = 9f; setTextColor(emerald); typeface = Typeface.DEFAULT_BOLD
        })
        val liveTicker = TextView(this).apply {
            text = "Waiting for configured WebSocket feed…"
            textSize = 14f; setTextColor(white); typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(7), 0, dp(2))
        }
        liveTickView = liveTicker
        streamCard.addView(liveTicker)
        streamCard.addView(TextView(this).apply {
            text = "Only this ticker is a live quote when connected. Demo index/watchlist values below remain illustrative until a licensed summary feed is configured."
            textSize = 9f; setTextColor(muted)
        })
        content.addView(streamCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        val watchTitle = TextView(this).apply { text = "WATCHLIST"; textSize = 10f; setTextColor(emerald); typeface = Typeface.DEFAULT_BOLD; letterSpacing = .16f; setPadding(2, dp(9), 0, dp(9)) }
        content.addView(watchTitle)
        data.watchlist.forEach { quote ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(13), dp(11), dp(13), dp(11)); background = card() }
            val identity = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            identity.addView(TextView(this).apply { text = quote.symbol; textSize = 13f; setTextColor(white); typeface = Typeface.DEFAULT_BOLD })
            identity.addView(TextView(this).apply { text = quote.name; textSize = 9f; setTextColor(muted) })
            row.addView(identity, LinearLayout.LayoutParams(0, -2, 1f))
            val quoteBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.END }
            quoteBox.addView(TextView(this).apply { text = String.format(Locale.US, "%,.2f", quote.price); textSize = 12f; setTextColor(white) })
            quoteBox.addView(TextView(this).apply { text = pct(quote.changePct); textSize = 10f; setTextColor(if (quote.changePct >= 0) emerald else red) })
            row.addView(quoteBox)
            content.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) })
        }

        val portfolio = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(15), dp(14), dp(15), dp(14)); background = card() }
        portfolio.addView(TextView(this).apply { text = "PORTFOLIO SNAPSHOT"; textSize = 9f; setTextColor(muted); letterSpacing = .14f })
        portfolio.addView(TextView(this).apply {
            text = data.portfolioValue?.let { money(it) } ?: "Connect portfolio source"; textSize = 20f; setTextColor(white); typeface = Typeface.DEFAULT_BOLD; setPadding(0, dp(7), 0, dp(3))
        })
        portfolio.addView(TextView(this).apply {
            text = data.portfolioChangePct?.let { "${pct(it)} • period change" } ?: "Portfolio value is optional in your feed"
            textSize = 10f; setTextColor(data.portfolioChangePct?.let { if (it >= 0) emerald else red } ?: muted)
        })
        content.addView(portfolio, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6); bottomMargin = dp(12) })

        val note = TextView(this).apply {
            text = if (data.isConnected) "Connected to configured market-data endpoint. Check the provider timestamp and terms." else "This screen currently shows illustrative DEMO DATA, not live market prices. Connect your own licensed market-data API to enable live quotes."
            textSize = 10f; setTextColor(muted); setPadding(dp(3), dp(4), dp(3), dp(10))
        }
        content.addView(note)
        val refresh = Button(this).apply {
            text = "REFRESH MARKET DATA"; isAllCaps = false; textSize = 10f; setTextColor(bg)
            background = GradientDrawable().apply { setColor(emerald); cornerRadius = dp(14).toFloat() }
            setOnClickListener { refreshFromApi() }
        }
        content.addView(refresh, LinearLayout.LayoutParams(-1, dp(44)))
    }

    private fun refreshFromApi() {
        status.text = "Checking configured data feed…"
        thread {
            val live = InvestorMarketData.fetch()
            runOnUiThread {
                if (live != null) {
                    status.text = "Feed connected • ${live.asOf.ifBlank { "provider timestamp unavailable" }}"
                    render(live)
                } else {
                    status.text = "Preview mode • configure a market-data API for live prices"
                    render(InvestorMarketData.demo())
                }
            }
        }
    }
}
