package com.luxury.launcher

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin

class WallpaperGalleryActivity : Activity() {
    private val bg = Color.rgb(7, 12, 15)
    private val panel = Color.rgb(17, 27, 29)
    private val mint = Color.rgb(76, 220, 164)
    private val ivory = Color.rgb(239, 247, 242)
    private val muted = Color.rgb(147, 171, 160)

    private data class Wall(val id: String, val title: String, val description: String, val live: Boolean = false)
    private val walls = listOf(
        Wall("nature-moss", "Moss Garden", "Nature • botanical green and soft light"),
        Wall("sakura-pastel", "Sakura Dawn", "Pastel • sakura pink and ivory"),
        Wall("linen-minimal", "Linen Minimal", "Minimal • warm paper and calm geometry"),
        Wall("cosmic-orbit", "Cosmic Orbit", "Space • deep violet and stellar points"),
        Wall("investor-terminal", "Investor Terminal", "Investor • candlestick chart and emerald data grid"),
        Wall("bull-bear", "Bull & Bear", "Investor • market pulse and opposing forces"),
        Wall("market-depth", "Market Depth", "Investor • order-book inspired teal"),
        Wall("blue-chip", "Blue Chip", "Investor • institutional navy and silver"),
        Wall("investor-live-emerald", "Investor Live Emerald", "LIVE • animated ticker and market chart", true),
        Wall("investor-live-bullbear", "Bull & Bear Motion", "LIVE • moving market pulse in ruby and emerald", true),
        Wall("investor-live-aurora", "Aurora Market Flow", "LIVE • flowing aurora and market trace", true)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(24), dp(18), dp(14))
            setBackgroundColor(bg)
        }
        root.addView(TextView(this).apply {
            text = "A U R U M   /   WALLPAPER ATELIER"
            textSize = 9f; letterSpacing = .18f; setTextColor(mint)
        })
        root.addView(TextView(this).apply {
            text = "Wallpapers"
            textSize = 29f; setTextColor(ivory); setPadding(0, dp(5), 0, dp(3))
        })
        root.addView(TextView(this).apply {
            text = "Static art and animated market-inspired scenes. Live prices appear only after a real data stream is configured."
            textSize = 10f; setTextColor(muted); setPadding(0, 0, 0, dp(14))
        })
        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply {
            text = "AURUM WALLPAPER ENGINE  •  LIVE PREVIEW IS BATTERY AWARE"
            textSize = 8f; gravity = Gravity.CENTER; setTextColor(muted)
        }, LinearLayout.LayoutParams(-1, dp(28)))
        setContentView(root)

        walls.forEach { wall ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(13), dp(13), dp(13), dp(13))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(panel); cornerRadius = dp(18).toFloat(); setStroke(dp(1), 0x4451C59B)
                }
            }
            val preview = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                setImageBitmap(renderWallpaperPreview(wall.id, 360, 560))
            }
            card.addView(preview, LinearLayout.LayoutParams(dp(76), dp(112)))
            val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
            info.addView(TextView(this).apply {
                text = wall.title + if (wall.live) "  •  LIVE" else "  •  STATIC"
                textSize = 13f; setTextColor(ivory)
            })
            info.addView(TextView(this).apply {
                text = wall.description
                textSize = 9f; setTextColor(muted); setPadding(0, dp(4), 0, dp(8))
            })
            info.addView(Button(this).apply {
                text = if (wall.live) "PREVIEW & APPLY LIVE" else "APPLY WALLPAPER"
                isAllCaps = false; textSize = 9f; setTextColor(if (wall.live) bg else ivory)
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(if (wall.live) mint else Color.rgb(40, 58, 53)); cornerRadius = dp(12).toFloat()
                }
                setOnClickListener {
                    if (wall.live) applyLiveWallpaper(wall.id) else applyStaticWallpaper(wall.id)
                }
            })
            card.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
            list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun applyStaticWallpaper(id: String) {
        Thread {
            try {
                val bitmap = renderWallpaperPreview(id, 1440, 3200)
                val manager = WallpaperManager.getInstance(this)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    manager.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
                } else {
                    manager.setBitmap(bitmap)
                }
                runOnUiThread { Toast.makeText(this, "Wallpaper diterapkan.", Toast.LENGTH_SHORT).show() }
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this, "Gagal menerapkan wallpaper: ${e.message}", Toast.LENGTH_LONG).show() }
            }
        }.start()
    }

    private fun applyLiveWallpaper(styleId: String) {
        try {
            getSharedPreferences("aurum_wallpaper", MODE_PRIVATE).edit()
                .putString("wallpaper_style", styleId).apply()
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    ComponentName(this@WallpaperGalleryActivity, AuroraLiveWallpaperService::class.java))
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Pemilih live wallpaper tidak tersedia: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun renderWallpaperPreview(id: String, width: Int, height: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val palette = when (id) {
            "nature-moss" -> intArrayOf(Color.rgb(27, 57, 42), Color.rgb(12, 35, 29), Color.rgb(5, 16, 14))
            "sakura-pastel" -> intArrayOf(Color.rgb(236, 174, 192), Color.rgb(119, 75, 102), Color.rgb(41, 31, 49))
            "linen-minimal" -> intArrayOf(Color.rgb(222, 208, 183), Color.rgb(140, 122, 98), Color.rgb(49, 48, 43))
            "cosmic-orbit" -> intArrayOf(Color.rgb(57, 38, 105), Color.rgb(22, 22, 58), Color.rgb(4, 7, 22))
            "bull-bear", "investor-live-bullbear" -> intArrayOf(Color.rgb(14, 18, 23), Color.rgb(33, 19, 25), Color.rgb(5, 8, 12))
            "market-depth" -> intArrayOf(Color.rgb(7, 28, 34), Color.rgb(9, 17, 29), Color.rgb(3, 9, 14))
            "aurora-wealth", "investor-live-aurora" -> intArrayOf(Color.rgb(6, 37, 36), Color.rgb(17, 38, 43), Color.rgb(5, 10, 18))
            "blue-chip" -> intArrayOf(Color.rgb(10, 27, 53), Color.rgb(15, 25, 43), Color.rgb(5, 9, 20))
            else -> intArrayOf(Color.rgb(5, 28, 22), Color.rgb(8, 19, 22), Color.rgb(3, 8, 12))
        }
        p.shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), palette, null, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), p)
        p.shader = null
        val investorStyle = id in setOf("investor-terminal", "bull-bear", "market-depth", "blue-chip")
        if (investorStyle) {
            p.color = 0x223BD49B
            p.strokeWidth = maxOf(1f, width / 700f)
            for (i in 1..7) c.drawLine(0f, height * i / 9f, width.toFloat(), height * i / 9f, p)
            for (i in 1..5) c.drawLine(width * i / 6f, height * .15f, width * i / 6f, height * .80f, p)
            val chart = Path()
            for (i in 0..100) {
                val x = width * i / 100f
                val y = height * (.48f - .09f * sin(i * .11f) - .035f * sin(i * .31f))
                if (i == 0) chart.moveTo(x, y) else chart.lineTo(x, y)
            }
            p.style = Paint.Style.STROKE
            p.strokeWidth = width * .004f
            p.color = if (id == "bull-bear") 0xFFE7A17F.toInt() else 0xFF56DDA9.toInt()
            c.drawPath(chart, p)
            p.style = Paint.Style.FILL
            for (i in 0..18) {
                val x = width * (.08f + i * .046f)
                val y = height * (.69f + .025f * sin(i * .8f))
                p.color = if (i % 4 == 0) 0xFFE77D86.toInt() else 0xFF43CD99.toInt()
                c.drawRect(x, y - height * .018f, x + width * .012f, y + height * .014f, p)
                c.drawLine(x + width * .006f, y - height * .03f, x + width * .006f, y + height * .025f, p)
            }
            p.color = 0xFFECF7F1.toInt()
            p.textSize = width * .052f
            c.drawText("A U R U M", width * .08f, height * .12f, p)
            p.color = 0xFF88B7A1.toInt()
            p.textSize = width * .022f
            c.drawText("INVESTOR COLLECTION", width * .08f, height * .15f, p)
            p.color = 0xFFB7D3C4.toInt()
            p.textSize = width * .026f
            c.drawText("MARKET INTELLIGENCE  /  LIVE DATA WHEN CONNECTED", width * .08f, height * .91f, p)
        } else {
            p.style = Paint.Style.FILL
            when (id) {
                "nature-moss" -> {
                    for (i in 0..24) {
                        val x = width * (((i * 37) % 97) / 100f)
                        val y = height * (((i * 53) % 83) / 100f)
                        val radius = width * (.025f + (i % 4) * .012f)
                        p.color = if (i % 2 == 0) 0x447EC78B.toInt() else 0x3355A878.toInt()
                        c.drawCircle(x, y, radius, p)
                    }
                    p.color = 0xFFDAE9CF.toInt(); p.textSize = width * .05f
                    c.drawText("MOSS  /  STILLNESS", width * .08f, height * .88f, p)
                }
                "sakura-pastel" -> {
                    for (i in 0..19) {
                        val x = width * (((i * 29) % 94) / 100f)
                        val y = height * (((i * 41) % 84) / 100f)
                        val r = width * (.018f + (i % 3) * .009f)
                        p.color = if (i % 2 == 0) 0x88FFE7F0.toInt() else 0x66F7AFCB.toInt()
                        c.drawCircle(x, y, r, p)
                    }
                    p.color = 0xFFFFF2F6.toInt(); p.textSize = width * .054f
                    c.drawText("SAKURA  /  DAWN", width * .08f, height * .88f, p)
                }
                "linen-minimal" -> {
                    p.color = 0x337B6548
                    c.drawCircle(width * .78f, height * .37f, width * .42f, p)
                    p.color = 0x44F3E6CC
                    c.drawCircle(width * .78f, height * .37f, width * .29f, p)
                    p.color = 0xFF41372B.toInt(); p.textSize = width * .05f
                    c.drawText("LINEN  /  FORM", width * .08f, height * .88f, p)
                }
                else -> {
                    p.color = 0x55B7A3FF.toInt()
                    c.drawCircle(width * .7f, height * .38f, width * .22f, p)
                    p.color = 0x887ED8FF.toInt(); p.style = Paint.Style.STROKE
                    p.strokeWidth = width * .006f
                    c.drawCircle(width * .7f, height * .38f, width * .34f, p)
                    c.drawCircle(width * .7f, height * .38f, width * .43f, p)
                    p.style = Paint.Style.FILL
                    for (i in 0..34) {
                        p.color = 0xAAB8C8FF.toInt()
                        c.drawCircle(width * (((i * 31) % 97) / 100f), height * (((i * 47) % 88) / 100f), width * .003f, p)
                    }
                    p.color = 0xFFE6E4FF.toInt(); p.textSize = width * .05f
                    c.drawText("COSMIC  /  ORBIT", width * .08f, height * .88f, p)
                }
            }
            p.color = 0x99FFFFFF.toInt()
            p.textSize = width * .024f
            c.drawText("A U R U M  •  THEME UNIVERSE", width * .08f, height * .93f, p)
        }
        return bitmap
    }
}
