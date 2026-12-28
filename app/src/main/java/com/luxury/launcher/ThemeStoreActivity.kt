package com.luxury.launcher

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.widget.*
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.concurrent.thread

data class AurumTheme(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val accent: Int,
    val background: Int,
    val surface: Int,
    val text: Int,
    val isLive: Boolean = false,
    val icon: String = "✦"
)

class ThemeStoreActivity : Activity() {
    private val gold = Color.rgb(218, 183, 112)
    private val ivory = Color.rgb(245, 239, 225)
    private val muted = Color.rgb(166, 157, 139)
    private val prefs by lazy { getSharedPreferences("aurum_theme", MODE_PRIVATE) }
    private lateinit var list: LinearLayout
    private lateinit var status: TextView
    private lateinit var search: EditText
    private lateinit var categoryRow: LinearLayout
    private var selectedCategory = "Semua"
    private var page = 1
    private var remoteTotal = 0
    private var loading = false
    private val pageSize = 30
    private val categories = listOf(
        "Semua", "Nature", "Anime", "Minimal", "AMOLED", "Glass", "Gradient",
        "Gaming", "Space", "Automotive", "Travel", "Seasonal", "Sports",
        "Productivity", "Investor"
    )

    companion object {
        // Deploy API catalog HTTPS and change this endpoint. API owns actual catalog count and paging.
        private const val CATALOG_URL = "https://YOUR-DOMAIN.example/api/themes"
    }

    private val localThemes = listOf(
        t("moss-garden", "Moss Garden", "Nature", "Forest green • botanical calm", 0xFF7FA276.toInt(), 0xFF142019.toInt(), 0xFF24362A.toInt(), 0xFFF2F4E9.toInt(), icon="❧"),
        t("ocean-glass", "Ocean Glass", "Nature", "Sea blue • translucent layers", 0xFF54B9C5.toInt(), 0xFF071A24.toInt(), 0xFF123440.toInt(), 0xFFEAFBFF.toInt(), true, "≈"),
        t("sakura-dawn", "Sakura Dawn", "Nature", "Blush pink • spring atmosphere", 0xFFE7A5B5.toInt(), 0xFF2D1B25.toInt(), 0xFF4A2C3B.toInt(), 0xFFFFF0F4.toInt(), true, "✿"),
        t("anime-neon", "Anime Neon", "Anime", "Electric violet • character-inspired", 0xFFB28CFF.toInt(), 0xFF130D24.toInt(), 0xFF2B1B45.toInt(), 0xFFF6F0FF.toInt(), true, "✧"),
        t("manga-paper", "Manga Paper", "Anime", "Ink black • warm paper", 0xFF292929.toInt(), 0xFFF4EBD9.toInt(), 0xFFE7DCC8.toInt(), 0xFF24211D.toInt(), icon="▤"),
        t("pastel-kawaii", "Pastel Kawaii", "Anime", "Soft pastel • playful icons", 0xFFDA9DCB.toInt(), 0xFFFFF0F7.toInt(), 0xFFFFDDEB.toInt(), 0xFF49364A.toInt(), icon="♡"),
        t("linen-light", "Linen Light", "Minimal", "Warm ivory • quiet typography", 0xFF9B8056.toInt(), 0xFFF5F0E5.toInt(), 0xFFE9E0D1.toInt(), 0xFF28251F.toInt(), icon="□"),
        t("mono-studio", "Mono Studio", "Minimal", "Black and white • editorial", 0xFF777777.toInt(), 0xFFF3F3F3.toInt(), 0xFFE1E1E1.toInt(), 0xFF1B1B1B.toInt(), icon="◫"),
        t("soft-sand", "Soft Sand", "Minimal", "Beige • natural softness", 0xFFB89A72.toInt(), 0xFFF2E9DA.toInt(), 0xFFE5D8C3.toInt(), 0xFF3D3328.toInt(), icon="◇"),
        t("obsidian-gold", "Obsidian Gold", "AMOLED", "Deep black • champagne gold", 0xFFDAB770.toInt(), 0xFF090909.toInt(), 0xFF211D16.toInt(), 0xFFF5EFE1.toInt(), icon="◆"),
        t("crimson-amoled", "Crimson AMOLED", "AMOLED", "OLED black • ruby accents", 0xFFFF5364.toInt(), 0xFF080607.toInt(), 0xFF211015.toInt(), 0xFFFFEEF0.toInt(), icon="♦"),
        t("emerald-amoled", "Emerald AMOLED", "AMOLED", "OLED black • emerald glow", 0xFF36D59A.toInt(), 0xFF050B09.toInt(), 0xFF10241C.toInt(), 0xFFE8FFF4.toInt(), icon="✦"),
        t("liquid-chrome", "Liquid Chrome", "Glass", "Frosted silver • glass surfaces", 0xFF9FC4D8.toInt(), 0xFF18212A.toInt(), 0xAAE4F2FA.toInt(), 0xFFF5FBFF.toInt(), true, "◌"),
        t("violet-frost", "Violet Frost", "Glass", "Lavender glass • soft blur mood", 0xFFC7A7FF.toInt(), 0xFF191329.toInt(), 0xAA51466B.toInt(), 0xFFF9F3FF.toInt(), true, "❋"),
        t("crystal-clear", "Crystal Clear", "Glass", "Ice blue • luminous panels", 0xFF7EDDF2.toInt(), 0xFF10212A.toInt(), 0xAA31566A.toInt(), 0xFFF1FCFF.toInt(), true, "◇"),
        t("sunset-flow", "Sunset Flow", "Gradient", "Coral to amber • warm gradient", 0xFFFF986B.toInt(), 0xFF2A1420.toInt(), 0xFF512B35.toInt(), 0xFFFFF2E8.toInt(), true, "☼"),
        t("aurora-wave", "Aurora Wave", "Gradient", "Teal aurora • animated backdrop", 0xFF71D9C4.toInt(), 0xFF081D28.toInt(), 0xFF153D48.toInt(), 0xFFE8FFFA.toInt(), true, "≈"),
        t("lavender-sky", "Lavender Sky", "Gradient", "Lilac and periwinkle layers", 0xFF9B9AF8.toInt(), 0xFF181832.toInt(), 0xFF302F59.toInt(), 0xFFF2F0FF.toInt(), true, "☁"),
        t("cyber-arena", "Cyber Arena", "Gaming", "Neon lime • competitive energy", 0xFFCBFF3D.toInt(), 0xFF10140B.toInt(), 0xFF252F16.toInt(), 0xFFF6FFE5.toInt(), true, "⚡"),
        t("pro-gamer", "Pro Gamer", "Gaming", "Electric blue • esports style", 0xFF4CA9FF.toInt(), 0xFF071323.toInt(), 0xFF112C4C.toInt(), 0xFFEAF5FF.toInt(), true, "✦"),
        t("arcade-pixel", "Arcade Pixel", "Gaming", "Retro arcade • vivid pixels", 0xFFFF5CB8.toInt(), 0xFF190D20.toInt(), 0xFF32173B.toInt(), 0xFFFFEAF7.toInt(), icon="▦"),
        t("deep-space", "Deep Space", "Space", "Nebula violet • cosmic depth", 0xFFB08AFF.toInt(), 0xFF080817.toInt(), 0xFF1E1B3B.toInt(), 0xFFF3F0FF.toInt(), true, "✧"),
        t("lunar-silver", "Lunar Silver", "Space", "Moonlight • silver haze", 0xFFB9C9D8.toInt(), 0xFF101820.toInt(), 0xFF253442.toInt(), 0xFFF3F8FC.toInt(), true, "☾"),
        t("mars-red", "Mars Red", "Space", "Red planet • burnt orange", 0xFFE77C51.toInt(), 0xFF21110C.toInt(), 0xFF45251B.toInt(), 0xFFFFF0E7.toInt(), icon="◉"),
        t("carbon-fiber", "Carbon Fiber", "Automotive", "Graphite • performance finish", 0xFFE6B85C.toInt(), 0xFF101112.toInt(), 0xFF26292B.toInt(), 0xFFF5F5F2.toInt(), icon="◈"),
        t("racing-red", "Racing Red", "Automotive", "Track red • carbon black", 0xFFFF4B42.toInt(), 0xFF140A0A.toInt(), 0xFF321515.toInt(), 0xFFFFF0EF.toInt(), true, "🏁"),
        t("electric-drive", "Electric Drive", "Automotive", "Electric cyan • modern mobility", 0xFF4DE2E8.toInt(), 0xFF07191E.toInt(), 0xFF12353A.toInt(), 0xFFE9FFFF.toInt(), true, "⌁"),
        t("alpine-escape", "Alpine Escape", "Travel", "Mountain mist • alpine blue", 0xFF90BBD5.toInt(), 0xFF101F2B.toInt(), 0xFF233D4D.toInt(), 0xFFF1FAFF.toInt(), true, "⌖"),
        t("mediterranean", "Mediterranean", "Travel", "Coastal white • azure blue", 0xFF298CC6.toInt(), 0xFFF0F7F9.toInt(), 0xFFDCEBF0.toInt(), 0xFF18313D.toInt(), icon="✈"),
        t("tokyo-night", "Tokyo Night", "Travel", "Neon city • midnight purple", 0xFFFF70BB.toInt(), 0xFF130D22.toInt(), 0xFF2B1C3A.toInt(), 0xFFFFF0FA.toInt(), true, "⌑"),
        t("winter-glow", "Winter Glow", "Seasonal", "Frost white • cool blue", 0xFF87CFF0.toInt(), 0xFF101D2A.toInt(), 0xFF20394D.toInt(), 0xFFF0FAFF.toInt(), true, "❄"),
        t("autumn-leaves", "Autumn Leaves", "Seasonal", "Terracotta • amber leaves", 0xFFD78A50.toInt(), 0xFF21150F.toInt(), 0xFF3F291D.toInt(), 0xFFFFF1E4.toInt(), icon="🍂"),
        t("festive-light", "Festive Light", "Seasonal", "Ruby • evergreen celebration", 0xFFE5B85C.toInt(), 0xFF142018.toInt(), 0xFF263D2B.toInt(), 0xFFFFF8E8.toInt(), true, "✧"),
        t("court-side", "Court Side", "Sports", "Court orange • graphite", 0xFFFF9255.toInt(), 0xFF171412.toInt(), 0xFF33271F.toInt(), 0xFFFFF4EA.toInt(), icon="◉"),
        t("stadium-lights", "Stadium Lights", "Sports", "Pitch green • stadium glow", 0xFF79D98D.toInt(), 0xFF071A12.toInt(), 0xFF153323.toInt(), 0xFFEFFFF2.toInt(), true, "⚽"),
        t("executive-suite", "Executive Suite", "Productivity", "Warm slate • polished office", 0xFFB99C6B.toInt(), 0xFF20201D.toInt(), 0xFF34342E.toInt(), 0xFFF5F1E7.toInt(), icon="▤"),
        t("focus-paper", "Focus Paper", "Productivity", "Bright paper • calm contrast", 0xFF557D91.toInt(), 0xFFF5F7F7.toInt(), 0xFFE5ECEE.toInt(), 0xFF1E2E34.toInt(), icon="□"),
        t("market-terminal", "Market Terminal", "Investor", "Trading desk • emerald gain accents", 0xFF39D49A.toInt(), 0xFF07120F.toInt(), 0xFF142820.toInt(), 0xFFE9FFF4.toInt(), icon="▥"),
        t("bullion-investor", "Bullion Investor", "Investor", "Portfolio gold • understated data panels", 0xFFDAB770.toInt(), 0xFF11100D.toInt(), 0xFF292319.toInt(), 0xFFFFF7E7.toInt(), icon="◆"),
        t("blue-chip", "Blue Chip", "Investor", "Institutional blue • clean market board", 0xFF69B7FF.toInt(), 0xFF0A1422.toInt(), 0xFF172A42.toInt(), 0xFFEAF4FF.toInt(), icon="▤")
    )

    private fun t(id: String, name: String, category: String, description: String, accent: Int, bg: Int,
                  surface: Int, text: Int, live: Boolean = false, icon: String = "✦") =
        AurumTheme(id, name, category, description, accent, bg, surface, text, live, icon)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(9, 9, 9)
        window.navigationBarColor = Color.rgb(9, 9, 9)
        buildUi()
        renderLocalThemes()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, stroke: Int = 0) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(18).toFloat(); if (stroke != 0) setStroke(dp(1), stroke)
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(24), dp(18), dp(12))
            setBackgroundColor(Color.rgb(10, 11, 14))
        }
        root.addView(TextView(this).apply {
            text = "A U R U M   /   DISCOVERY"; textSize = 10f; letterSpacing = .19f
            setTextColor(gold); typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = "Theme Universe"; textSize = 28f; setTextColor(ivory); typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(5), 0, 0)
        })
        root.addView(TextView(this).apply {
            text = "Ribuan kemungkinan gaya. Temukan tampilan yang terasa milik Anda."
            textSize = 11f; setTextColor(muted); setPadding(0, dp(3), 0, dp(12))
        })
        search = EditText(this).apply {
            hint = "Cari tema, warna, atau suasana…"; setHintTextColor(muted); setTextColor(ivory)
            textSize = 13f; singleLine = true; setPadding(dp(15), 0, dp(15), 0)
            background = rounded(0xFF1B1D22.toInt(), 0x55777777)
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(46)))
        val categoryScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        categoryRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(12), 0, dp(10)) }
        categoryScroll.addView(categoryRow)
        root.addView(categoryScroll)
        status = TextView(this).apply {
            text = "${localThemes.size} preview tema bawaan • katalog online dapat memuat ribuan tema"
            textSize = 10f; setTextColor(muted); setPadding(0, 0, 0, dp(8))
        }
        root.addView(status)
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val bottom = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        bottom.addView(TextView(this).apply {
            text = "THEME PACKS • LIVE WALLPAPERS • INVESTOR DESK"; textSize = 8f; setTextColor(gold)
        }, LinearLayout.LayoutParams(0, dp(34), 1f))
        bottom.addView(Button(this).apply {
            text = "ONLINE CATALOG"; textSize = 9f; isAllCaps = false; setTextColor(gold)
            background = rounded(0xFF252117.toInt(), 0x667B6848)
            setOnClickListener { loadRemoteCatalog(reset = true) }
        })
        root.addView(bottom)
        setContentView(root)
        buildCategoryChips()
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { renderLocalThemes() }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun buildCategoryChips() {
        categoryRow.removeAllViews()
        categories.forEach { category ->
            val selected = category == selectedCategory
            val chip = TextView(this).apply {
                text = category; textSize = 10f; setTextColor(if (selected) Color.rgb(20, 18, 14) else ivory)
                gravity = Gravity.CENTER; setPadding(dp(14), 0, dp(14), 0)
                background = rounded(if (selected) gold else 0xFF20232A.toInt(), if (selected) 0 else 0x554C535E)
                setOnClickListener {
                    selectedCategory = category; buildCategoryChips(); renderLocalThemes()
                }
            }
            categoryRow.addView(chip, LinearLayout.LayoutParams(-2, dp(34)).apply { marginEnd = dp(7) })
        }
    }

    private fun renderLocalThemes() {
        if (!::list.isInitialized) return
        list.removeAllViews()
        val q = search.text?.toString()?.trim()?.lowercase(Locale.getDefault()).orEmpty()
        val filtered = localThemes.filter {
            (selectedCategory == "Semua" || it.category == selectedCategory) &&
                (q.isEmpty() || it.name.lowercase(Locale.getDefault()).contains(q) ||
                    it.description.lowercase(Locale.getDefault()).contains(q) || it.category.lowercase(Locale.getDefault()).contains(q))
        }
        filtered.forEach { addThemeCard(it) }
        status.text = "${filtered.size} preview tema • katalog online dapat memuat ribuan tema"
        if (filtered.isEmpty()) list.addView(TextView(this).apply {
            text = "Belum ada preview pada kategori ini. Hubungkan katalog online untuk memuat lebih banyak tema."
            setTextColor(muted); textSize = 12f; gravity = Gravity.CENTER; setPadding(dp(20), dp(30), dp(20), dp(30))
        })
    }

    private fun addThemeCard(theme: AurumTheme) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; setPadding(dp(13), dp(13), dp(13), dp(13))
            background = rounded(0xFF191C22.toInt(), 0x334D5360)
        }
        val preview = TextView(this).apply {
            text = theme.icon; textSize = 28f; gravity = Gravity.CENTER; setTextColor(theme.accent)
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(theme.surface, theme.background)).apply { cornerRadius = dp(15).toFloat(); setStroke(dp(1), theme.accent and 0x66FFFFFF) }
        }
        card.addView(preview, LinearLayout.LayoutParams(dp(66), dp(78)))
        val details = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, dp(5), 0) }
        val titleLine = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        titleLine.addView(TextView(this).apply {
            text = theme.name; textSize = 14f; setTextColor(ivory); typeface = Typeface.DEFAULT_BOLD
        }, LinearLayout.LayoutParams(0, -2, 1f))
        titleLine.addView(TextView(this).apply {
            text = if (theme.isLive) "LIVE" else "STATIC"; textSize = 8f; setTextColor(theme.accent)
        })
        details.addView(titleLine)
        details.addView(TextView(this).apply {
            text = "${theme.category.uppercase(Locale.getDefault())}  •  ${theme.description}"
            textSize = 9f; setTextColor(muted); setPadding(0, dp(4), 0, dp(7)); maxLines = 2
        })
        details.addView(Button(this).apply {
            text = "APPLY THEME"; textSize = 9f; isAllCaps = false; setTextColor(theme.background)
            background = rounded(theme.accent)
            setOnClickListener { applyTheme(theme) }
        }, LinearLayout.LayoutParams(-1, dp(34)))
        card.addView(details, LinearLayout.LayoutParams(0, -2, 1f))
        list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) })
    }

    private fun applyTheme(theme: AurumTheme) {
        prefs.edit()
            .putInt("accent", theme.accent)
            .putInt("background", theme.background)
            .putInt("surface", theme.surface)
            .putInt("text", theme.text)
            .putString("theme_id", theme.id)
            .putString("theme_name", theme.name)
            .putBoolean("changed", true)
            .apply()
        AlertDialog.Builder(this)
            .setTitle("${theme.icon}  ${theme.name}")
            .setMessage("Tema diterapkan pada palet dasar AURUM. Beberapa elemen lanjutan, ikon pack, dan live wallpaper memerlukan paket aset yang didukung.")
            .setPositiveButton("SELESAI", null)
            .show()
    }

    private fun loadRemoteCatalog(reset: Boolean) {
        if (loading) return
        if (CATALOG_URL.contains("YOUR-DOMAIN")) {
            status.text = "API katalog belum dikonfigurasi. Preview lokal tetap tersedia; ganti CATALOG_URL di ThemeStoreActivity.kt."
            return
        }
        if (reset) page = 1
        loading = true
        status.text = "Memuat katalog online…"
        val query = search.text?.toString().orEmpty()
        val category = if (selectedCategory == "Semua") "" else selectedCategory
        thread {
            var connection: HttpURLConnection? = null
            try {
                val url = "$CATALOG_URL?page=$page&limit=$pageSize&category=${java.net.URLEncoder.encode(category, "UTF-8")}&query=${java.net.URLEncoder.encode(query, "UTF-8")}"
                connection = URL(url).openConnection() as HttpURLConnection
                connection.connectTimeout = 12000; connection.readTimeout = 12000; connection.requestMethod = "GET"
                val code = connection.responseCode
                val body = (if (code in 200..299) connection.inputStream else connection.errorStream).bufferedReader().use { it.readText() }
                if (code !in 200..299) error("HTTP $code")
                val json = org.json.JSONObject(body)
                val themes = json.optJSONArray("themes") ?: JSONArray()
                remoteTotal = json.optInt("total", 0)
                val parsed = ArrayList<AurumTheme>()
                for (i in 0 until themes.length()) {
                    val item = themes.optJSONObject(i) ?: continue
                    parsed.add(AurumTheme(
                        item.optString("id", "remote-$page-$i"),
                        item.optString("name", "Theme"),
                        item.optString("category", category.ifBlank { "Community" }),
                        item.optString("description", "Community theme"),
                        parseColor(item.optString("accent", "#DAB770"), gold),
                        parseColor(item.optString("background", "#101014"), 0xFF101014.toInt()),
                        parseColor(item.optString("surface", "#25252A"), 0xFF25252A.toInt()),
                        parseColor(item.optString("text", "#F5EFE1"), ivory),
                        item.optString("type", "static").equals("live", true),
                        item.optString("icon", "✦")
                    ))
                }
                runOnUiThread {
                    if (reset) list.removeAllViews()
                    parsed.forEach { addThemeCard(it) }
                    status.text = "${parsed.size} tema dimuat • total katalog: $remoteTotal • halaman $page"
                    page++
                    if (json.optBoolean("has_more", false)) {
                        list.addView(Button(this).apply {
                            text = "LOAD MORE THEMES"; isAllCaps = false; setTextColor(gold)
                            background = rounded(0xFF24211A.toInt(), 0x667B6848)
                            setOnClickListener { loadRemoteCatalog(reset = false) }
                        }, LinearLayout.LayoutParams(-1, dp(44)).apply { bottomMargin = dp(12) })
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = "Gagal memuat katalog: ${e.message}" }
            } finally {
                connection?.disconnect()
                loading = false
            }
        }
    }

    private fun parseColor(value: String, fallback: Int): Int = try {
        Color.parseColor(value)
    } catch (_: Exception) { fallback }
}
