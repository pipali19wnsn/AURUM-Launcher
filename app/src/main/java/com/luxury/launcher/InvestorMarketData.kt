package com.luxury.launcher

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Investor dashboard data contract.
 * Configure a secure HTTPS backend. Never embed a paid market-data API secret in the APK.
 */
object InvestorMarketData {
    const val MARKET_SUMMARY_URL = "https://YOUR-DOMAIN.example/api/market/summary"

    data class Snapshot(
        val indexSymbol: String,
        val indexName: String,
        val indexValue: Double,
        val indexChangePct: Double,
        val marketStatus: String,
        val asOf: String,
        val watchlist: List<Quote>,
        val portfolioValue: Double?,
        val portfolioChangePct: Double?,
        val sparkline: String,
        val isConnected: Boolean
    )

    data class Quote(val symbol: String, val name: String, val price: Double, val changePct: Double)

    fun fetch(): Snapshot? {
        if (MARKET_SUMMARY_URL.contains("YOUR-DOMAIN")) return null
        var connection: HttpURLConnection? = null
        return try {
            connection = URL(MARKET_SUMMARY_URL).openConnection() as HttpURLConnection
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            connection.requestMethod = "GET"
            val code = connection.responseCode
            if (code !in 200..299) return null
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val indices = json.optJSONArray("indices")
            val index = indices?.optJSONObject(0) ?: JSONObject()
            val quotes = json.optJSONArray("watchlist")
            val watchlist = ArrayList<Quote>()
            if (quotes != null) {
                for (i in 0 until quotes.length()) {
                    val item = quotes.optJSONObject(i) ?: continue
                    watchlist.add(Quote(
                        item.optString("symbol", "-"), item.optString("name", ""),
                        item.optDouble("price", 0.0), item.optDouble("changePct", 0.0)
                    ))
                }
            }
            val portfolio = json.optJSONObject("portfolio")
            Snapshot(
                index.optString("symbol", "IHSG"), index.optString("name", "IDX Composite"),
                index.optDouble("value", 0.0), index.optDouble("changePct", 0.0),
                json.optString("marketStatus", "UNKNOWN"), json.optString("asOf", ""),
                watchlist, if (portfolio?.has("value") == true) portfolio.optDouble("value") else null,
                if (portfolio?.has("changePct") == true) portfolio.optDouble("changePct") else null,
                json.optString("sparkline", "▁▂▃▂▄▅▆▅▇"),
                true
            )
        } catch (_: Exception) { null }
        finally { connection?.disconnect() }
    }

    /** Clearly marked demo figures. These are illustrations, never live market quotes. */
    fun demo(): Snapshot = Snapshot(
        "IHSG", "IDX Composite", 7245.32, 0.62, "SIMULATION", "DEMO DATA",
        listOf(
            Quote("BBCA", "Bank Central Asia", 9850.0, 0.82),
            Quote("BBRI", "Bank Rakyat Indonesia", 4120.0, -0.36),
            Quote("TLKM", "Telkom Indonesia", 2980.0, 1.14),
            Quote("ASII", "Astra International", 5075.0, 0.25),
            Quote("ANTM", "Aneka Tambang", 1680.0, -0.71)
        ),
        125000000.0, 1.28, "▁▂▃▂▄▅▆▅▇", false
    )
}
