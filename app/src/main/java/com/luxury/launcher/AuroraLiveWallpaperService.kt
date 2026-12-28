package com.luxury.launcher

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin

/** Animated emerald investor wallpaper. Market ticker is updated only when the configured stream sends ticks. */
class AuroraLiveWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = InvestorEngine()

    inner class InvestorEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var visible = false
        private var phase = 0f
        private val task = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible) handler.postDelayed(this, 33L)
            }
        }

        override fun onVisibilityChanged(isVisible: Boolean) {
            visible = isVisible
            handler.removeCallbacks(task)
            if (visible) {
                InvestorStreamClient.start(this@AuroraLiveWallpaperService, "wallpaper")
                handler.post(task)
            } else {
                InvestorStreamClient.stop("wallpaper")
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            drawFrame()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visible = false
            handler.removeCallbacks(task)
            InvestorStreamClient.stop("wallpaper")
            super.onSurfaceDestroyed(holder)
        }

        private fun drawFrame() {
            var canvas: Canvas? = null
            try {
                canvas = surfaceHolder.lockCanvas()
                if (canvas == null) return
                val w = canvas.width.toFloat()
                val h = canvas.height.toFloat()
                val styleId = getSharedPreferences("aurum_wallpaper", MODE_PRIVATE)
                    .getString("wallpaper_style", "investor-live-emerald") ?: "investor-live-emerald"
                val palette = when (styleId) {
                    "investor-live-bullbear" -> intArrayOf(Color.rgb(31, 16, 25), Color.rgb(12, 17, 25), Color.rgb(5, 8, 12))
                    "investor-live-aurora" -> intArrayOf(Color.rgb(5, 35, 37), Color.rgb(8, 18, 31), Color.rgb(3, 8, 13))
                    else -> intArrayOf(Color.rgb(5, 24, 19), Color.rgb(7, 13, 19), Color.rgb(2, 7, 10))
                }
                val accent = when (styleId) {
                    "investor-live-bullbear" -> 0xFFFF9A86.toInt()
                    "investor-live-aurora" -> 0xFF70D9E7.toInt()
                    else -> 0xFF54E5AD.toInt()
                }
                canvas.drawColor(Color.rgb(4, 13, 11))

                paint.shader = LinearGradient(0f, 0f, w, h,
                    palette,
                    null, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h, paint)
                paint.shader = RadialGradient(w * .75f, h * .22f, w * .62f,
                    intArrayOf((0x55000000 or (accent and 0x00FFFFFF)), 0x0020A879), null, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h, paint)
                paint.shader = null

                // Fine market grid
                paint.color = 0x2236D99B
                paint.strokeWidth = 1f
                val grid = w / 12f
                var x = 0f
                while (x <= w) { canvas.drawLine(x, h * .20f, x, h * .76f, paint); x += grid }
                for (i in 0..8) canvas.drawLine(0f, h * (.22f + i * .065f), w, h * (.22f + i * .065f), paint)

                val prefs = getSharedPreferences("aurum_market_stream", MODE_PRIVATE)
                val ticker = prefs.getString("ticker_line", "MARKET FEED  /  WAITING FOR LIVE TICKS") ?: "MARKET FEED  /  WAITING FOR LIVE TICKS"
                val connected = prefs.getBoolean("connected", false)
                val stamp = prefs.getString("last_stamp", "") ?: ""
                val symbol = prefs.getString("last_symbol", "IHSG") ?: "IHSG"
                val price = prefs.getString("last_price", "") ?: ""

                // Plot the latest received exchange ticks. The animated fallback is decorative only
                // and is shown only when no real stream history has arrived yet.
                val seriesKey = "series_" + symbol.replace(Regex("[^A-Za-z0-9]+"), "_")
                val prices = prefs.getString(seriesKey, "").orEmpty().split(',').mapNotNull { it.toFloatOrNull() }
                val path = Path()
                val count = if (prices.size >= 2) prices.size - 1 else 90
                val minimum = prices.minOrNull() ?: 0f
                val maximum = prices.maxOrNull() ?: 1f
                val range = (maximum - minimum).takeIf { it > 0.000001f } ?: 1f
                for (i in 0..count) {
                    val px = w * i / count
                    val valueY = if (prices.size >= 2) {
                        val value = prices[i.coerceAtMost(prices.lastIndex)]
                        .49f - ((value - minimum) / range) * .16f
                    } else {
                        .49f - .10f * sin((i * .10f) + phase) - .045f * sin((i * .31f) - phase * .65f)
                    }
                    val py = h * valueY
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = w * .0045f
                paint.color = (accent and 0x00FFFFFF) or 0x44000000
                canvas.drawPath(path, paint)
                paint.strokeWidth = w * .0023f
                paint.color = accent
                canvas.drawPath(path, paint)
                paint.style = Paint.Style.FILL

                // Elegant candlesticks in the lower chart band
                for (i in 0..17) {
                    val cx = w * (.06f + i * .052f)
                    val cy = h * (.62f + .035f * sin(i * .7f + phase * .35f))
                    val up = i % 3 != 0
                    paint.color = if (up) 0xFF43D89A.toInt() else 0xFFE47E83.toInt()
                    paint.strokeWidth = w * .002f
                    canvas.drawLine(cx, cy - h * .018f, cx, cy + h * .018f, paint)
                    canvas.drawRoundRect(cx - w * .009f, cy - h * .012f, cx + w * .009f, cy + h * .010f, 4f, 4f, paint)
                }

                paint.textAlign = Paint.Align.LEFT
                paint.color = if (styleId == "investor-live-bullbear") 0xFFFFC2B2.toInt() else if (styleId == "investor-live-aurora") 0xFFB8F0F0.toInt() else 0xFF9BC9B5.toInt()
                paint.textSize = w * .027f
                canvas.drawText("A U R U M   /   INVESTOR LIVE", w * .07f, h * .105f, paint)
                paint.color = 0xFFF0FAF4.toInt()
                paint.textSize = w * .075f
                canvas.drawText("${symbol}", w * .07f, h * .205f, paint)
                if (price.isNotBlank()) {
                    paint.textSize = w * .043f
                    canvas.drawText(price, w * .07f, h * .255f, paint)
                }
                paint.color = if (connected) accent else 0xFFFFC66D.toInt()
                paint.textSize = w * .024f
                canvas.drawText(if (connected) "●  STREAM CONNECTED  •  $stamp" else "○  STREAM NOT CONNECTED", w * .07f, h * .295f, paint)

                paint.color = 0xFFB9CFC3.toInt()
                paint.textSize = w * .022f
                canvas.drawText(ticker.take(56), w * .07f, h * .83f, paint)
                paint.color = 0xFF719887.toInt()
                canvas.drawText("LIVE PRICES APPEAR WHEN NEW EXCHANGE TICKS ARRIVE", w * .07f, h * .865f, paint)
                paint.textSize = w * .021f
                canvas.drawText(SimpleDateFormat("EEEE  •  dd MMM yyyy", Locale.getDefault()).format(Date()), w * .07f, h * .92f, paint)
                phase += .035f
            } catch (_: Exception) {
                // Keep wallpaper alive even if a device-specific canvas operation fails.
            } finally {
                if (canvas != null) surfaceHolder.unlockCanvasAndPost(canvas)
            }
        }
    }
}
