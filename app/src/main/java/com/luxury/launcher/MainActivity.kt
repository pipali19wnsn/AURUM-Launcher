package com.luxury.launcher

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class LaunchApp(
    val label: String,
    val packageName: String,
    val icon: android.graphics.drawable.Drawable,
    val category: String
)

private data class FolderStyle(val title: String, val symbol: String, val description: String)

class MainActivity : Activity() {
    private val themePrefs by lazy { getSharedPreferences("aurum_theme", MODE_PRIVATE) }
    private val gold: Int get() = themePrefs.getInt("accent", Color.rgb(218, 183, 112))
    private val paleGold: Int get() = themePrefs.getInt("text", Color.rgb(241, 220, 173))
    private val ivory: Int get() = themePrefs.getInt("text", Color.rgb(245, 239, 225))
    private val muted = Color.rgb(166, 157, 139)
    private val hostId = 7431
    private val requestPickWidget = 7401
    private val requestConfigureWidget = 7402

    private lateinit var appWidgetManager: AppWidgetManager
    private lateinit var appWidgetHost: AppWidgetHost
    private lateinit var widgetContainer: LinearLayout
    private lateinit var folderGrid: GridLayout
    private lateinit var appGrid: GridLayout
    private lateinit var search: EditText
    private lateinit var allApps: List<LaunchApp>
    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val systemBarColor = themePrefs.getInt("background", Color.rgb(9, 9, 9))
        window.statusBarColor = systemBarColor
        window.navigationBarColor = systemBarColor
        val luminance = (0.2126 * Color.red(systemBarColor) + 0.7152 * Color.green(systemBarColor) + 0.0722 * Color.blue(systemBarColor)) / 255.0
        val lightBars = luminance > 0.55
        val lightStatusFlag = if (lightBars) View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR else 0
        val lightNavigationFlag = if (lightBars && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0
        window.decorView.systemUiVisibility = lightStatusFlag or lightNavigationFlag
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)

        appWidgetManager = AppWidgetManager.getInstance(this)
        appWidgetHost = AppWidgetHost(this, hostId)
        buildHome()
        loadApps()
        restoreWidgets()
    }


    override fun onResume() {
        super.onResume()
        if (themePrefs.getBoolean("changed", false)) {
            themePrefs.edit().putBoolean("changed", false).apply()
            recreate()
        }
    }

    override fun onStart() {
        super.onStart()
        try { appWidgetHost.startListening() } catch (_: Exception) { }
    }

    override fun onStop() {
        try { appWidgetHost.stopListening() } catch (_: Exception) { }
        super.onStop()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int, stroke: Int = 0): GradientDrawable =
        GradientDrawable().apply {
            val isDarkSurface = Color.alpha(color) > 220 && Color.red(color) < 55 && Color.green(color) < 55 && Color.blue(color) < 55
            val resolvedColor = if (isDarkSurface && themePrefs.contains("theme_id")) themePrefs.getInt("surface", color) else color
            setColor(resolvedColor)
            cornerRadius = dp(radius).toFloat()
            if (stroke != 0) setStroke(dp(1), stroke)
        }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
        }

    private fun premiumButton(label: String, prominent: Boolean = false, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 11f
            isAllCaps = false
            setTextColor(if (prominent) Color.rgb(24, 20, 13) else paleGold)
            background = rounded(
                if (prominent) gold else 0xFF211D16.toInt(),
                16,
                if (prominent) 0 else 0x99DAB770.toInt()
            )
            setPadding(dp(12), 0, dp(12), 0)
            setOnClickListener { action() }
        }

    private fun sectionLabel(value: String): TextView = text(value, 10f, gold, true).apply {
        letterSpacing = 0.18f
    }

    private fun addDivider(parent: LinearLayout, top: Int = 14, bottom: Int = 14) {
        val line = View(this).apply { setBackgroundColor(0x44DAB770) }
        parent.addView(line, LinearLayout.LayoutParams(-1, dp(1)).apply {
            topMargin = dp(top)
            bottomMargin = dp(bottom)
        })
    }

    private fun buildHome() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(10))
            val base = themePrefs.getInt("background", Color.rgb(9, 9, 9))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(base, base))
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brandBlock = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brandBlock.addView(text("A U R U M", 14f, paleGold, true).apply { letterSpacing = 0.25f })
        brandBlock.addView(text("THEME UNIVERSE  /  YOUR STYLE", 8f, muted, true))
        topRow.addView(brandBlock, LinearLayout.LayoutParams(0, -2, 1f))
        topRow.addView(premiumButton("INVESTOR", false) {
            startActivity(Intent(this, InvestorDashboardActivity::class.java))
        }, LinearLayout.LayoutParams(-2, dp(40)).apply { marginEnd = dp(5) })
        topRow.addView(premiumButton("WALLPAPER", false) {
            startActivity(Intent(this, WallpaperGalleryActivity::class.java))
        }, LinearLayout.LayoutParams(-2, dp(40)).apply { marginEnd = dp(5) })
        topRow.addView(premiumButton("THEMES", false) {
            startActivity(Intent(this, ThemeStoreActivity::class.java))
        }, LinearLayout.LayoutParams(-2, dp(40)))
        root.addView(topRow)

        val scroll = ScrollView(this).apply { isFillViewport = false }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val clock = text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()), 54f, ivory, true)
        content.addView(clock, LinearLayout.LayoutParams(-1, dp(68)))
        content.addView(text(SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(Date()), 12f, muted))
        content.addView(text("YOUR SPACE. YOUR SIGNATURE.", 9f, gold, true).apply {
            letterSpacing = 0.12f
            setPadding(0, dp(8), 0, 0)
        })

        val activeTheme = themePrefs.getString("theme_name", "Signature Black Gold") ?: "Signature Black Gold"
        content.addView(text("ACTIVE LOOK  /  $activeTheme", 9f, gold, true).apply { setPadding(0, dp(12), 0, 0) })

        addDivider(content, 17, 13)
        val widgetHeading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        widgetHeading.addView(sectionLabel("YOUR WIDGET STUDIO"), LinearLayout.LayoutParams(0, dp(36), 1f))
        widgetHeading.addView(premiumButton("＋ ADD WIDGET", true) { pickWidget() }, LinearLayout.LayoutParams(-2, dp(38)))
        content.addView(widgetHeading)
        content.addView(text("Pilih widget dari aplikasi yang terpasang. Tata letaknya mengikuti ukuran yang disediakan widget.", 10f, muted).apply {
            setPadding(0, 0, 0, dp(10))
        })

        widgetContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(2))
            background = rounded(0x331E1A13, 20, 0x557B6848)
        }
        val emptyWidgetHint = text("✧  Ruang widget premium Anda\nTambahkan jam, kalender, musik, cuaca, dan widget favorit.", 11f, muted).apply {
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(16), dp(12), dp(16))
            tag = "empty-widget-hint"
        }
        widgetContainer.addView(emptyWidgetHint, LinearLayout.LayoutParams(-1, dp(88)))
        content.addView(widgetContainer)

        addDivider(content, 18, 13)
        content.addView(sectionLabel("SMART FOLDERS"), LinearLayout.LayoutParams(-1, dp(25)))
        content.addView(text("Aplikasi dikelompokkan otomatis agar homescreen tetap rapi.", 10f, muted).apply {
            setPadding(0, 0, 0, dp(10))
        })
        folderGrid = GridLayout(this).apply { columnCount = 2; useDefaultMargins = false }
        content.addView(folderGrid, LinearLayout.LayoutParams(-1, -2))

        addDivider(content, 18, 13)
        content.addView(sectionLabel("APP LIBRARY"), LinearLayout.LayoutParams(-1, dp(24)))
        search = EditText(this).apply {
            hint = "Cari aplikasi atau folder"
            setHintTextColor(muted)
            setTextColor(ivory)
            textSize = 13f
            singleLine = true
            setPadding(dp(15), 0, dp(15), 0)
            background = rounded(0xFF1C1A16.toInt(), 16, 0x667B6848)
        }
        content.addView(search, LinearLayout.LayoutParams(-1, dp(46)).apply { bottomMargin = dp(10) })
        appGrid = GridLayout(this).apply { columnCount = 4; alignmentMode = GridLayout.ALIGN_BOUNDS }
        content.addView(appGrid, LinearLayout.LayoutParams(-1, -2))

        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(text("◆   CRAFTED FOR ELEGANCE   ◆", 9f, gold, true).apply {
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(-1, dp(28)))
        setContentView(root)

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                renderApps(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun loadApps() {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        allApps = packageManager.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { resolveInfo ->
                val info = resolveInfo.activityInfo ?: return@mapNotNull null
                try {
                    val label = resolveInfo.loadLabel(packageManager).toString()
                    LaunchApp(label, info.packageName, resolveInfo.loadIcon(packageManager), classifyApp(label, info.packageName, info.applicationInfo))
                } catch (_: Exception) { null }
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
        renderFolders()
        renderApps("")
    }

    private fun classifyApp(label: String, packageName: String, info: ApplicationInfo): String {
        val value = (label + " " + packageName).lowercase(Locale.getDefault())
        if (value.contains("google") || packageName.startsWith("com.google.")) return "Google"
        if (listOf("whatsapp", "telegram", "messenger", "instagram", "facebook", "tiktok", "snapchat", "discord", "wechat", "line", "twitter", "com.x.").any { value.contains(it) }) return "Sosial & Chat"
        if (listOf("camera", "gallery", "photos", "photo", "editor", "picsart", "lightroom", "capcut", "video editor").any { value.contains(it) }) return "Foto & Kreatif"
        if (listOf("spotify", "music", "youtube", "netflix", "prime video", "disney", "player", "video").any { value.contains(it) }) return "Hiburan"
        if (listOf("stock", "saham", "trading", "sekuritas", "investasi", "invest", "bibit", "ajaib", "stockbit", "ipot", "bareksa", "pluang", "indopremier").any { value.contains(it) }) return "Investasi"
        if (listOf("shop", "store", "market", "wallet", "bank", "pay", "finance", "ovo", "gopay", "dana", "shopee", "tokopedia", "lazada").any { value.contains(it) }) return "Belanja & Finansial"
        if (listOf("calendar", "office", "docs", "drive", "mail", "note", "task", "meeting", "zoom", "teams", "word", "excel").any { value.contains(it) }) return "Produktivitas"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && info.category == ApplicationInfo.CATEGORY_GAME) return "Games"
        if (listOf("game", "games", "com.supercell", "com.mobile.legends", "pubg", "freefire", "roblox").any { value.contains(it) }) return "Games"
        if (listOf("maps", "travel", "gojek", "grab", "transport", "flight").any { value.contains(it) }) return "Navigasi & Travel"
        return "Lainnya"
    }

    private fun renderFolders() {
        if (!::folderGrid.isInitialized || !::allApps.isInitialized) return
        folderGrid.removeAllViews()
        val styles = listOf(
            FolderStyle("Sosial & Chat", "◉", "Percakapan dan komunitas"),
            FolderStyle("Google", "G", "Ekosistem Google"),
            FolderStyle("Hiburan", "♫", "Musik, film, dan video"),
            FolderStyle("Foto & Kreatif", "✧", "Kamera dan kreasi"),
            FolderStyle("Produktivitas", "▤", "Kerja dan keseharian"),
            FolderStyle("Belanja & Finansial", "◇", "Belanja dan pembayaran"),
            FolderStyle("Investasi", "▥", "Saham dan aplikasi investasi"),
            FolderStyle("Games", "✦", "Semua permainan"),
            FolderStyle("Navigasi & Travel", "⌖", "Peta dan perjalanan"),
            FolderStyle("Lainnya", "⋯", "Aplikasi lainnya")
        )
        val grouped = allApps.groupBy { it.category }
        styles.filter { (grouped[it.title]?.isNotEmpty() == true) }.forEach { style ->
            val apps = grouped[style.title].orEmpty()
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(13), dp(12), dp(12), dp(12))
                background = rounded(0xFF191611.toInt(), 17, 0x557B6848)
                isClickable = true
                isFocusable = true
                setOnClickListener { openFolder(style.title, apps) }
            }
            val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            head.addView(TextView(this).apply {
                text = style.symbol
                textSize = 22f
                setTextColor(gold)
                gravity = Gravity.CENTER
                background = rounded(0xFF292216.toInt(), 13, 0x557B6848)
            }, LinearLayout.LayoutParams(dp(42), dp(42)))
            val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(9), 0, 0, 0) }
            titles.addView(text(style.title, 11f, ivory, true))
            titles.addView(text("${apps.size} aplikasi", 9f, muted))
            head.addView(titles, LinearLayout.LayoutParams(0, -2, 1f))
            head.addView(text("›", 22f, gold))
            card.addView(head)
            card.addView(text(style.description, 9f, muted).apply { setPadding(dp(2), dp(8), 0, 0) })
            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = dp(94)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(3), dp(3), dp(3), dp(3))
            }
            folderGrid.addView(card, params)
        }
    }

    private fun openFolder(title: String, apps: List<LaunchApp>) {
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
        }
        val scroll = ScrollView(this)
        val rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        apps.sortedBy { it.label.lowercase(Locale.getDefault()) }.forEach { app ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), dp(7), dp(8), dp(7))
                isClickable = true
                setOnClickListener { launchApp(app) }
            }
            row.addView(ImageView(this).apply { setImageDrawable(app.icon) }, LinearLayout.LayoutParams(dp(38), dp(38)))
            row.addView(text(app.label, 13f, ivory).apply { setPadding(dp(12), 0, 0, 0) }, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(text("OPEN", 8f, gold, true))
            rows.addView(row, LinearLayout.LayoutParams(-1, dp(52)))
        }
        scroll.addView(rows)
        list.addView(scroll, LinearLayout.LayoutParams(-1, dp(360)))
        AlertDialog.Builder(this)
            .setTitle("✦  $title")
            .setView(list)
            .setPositiveButton("SELESAI", null)
            .show()
    }

    private fun renderApps(query: String) {
        if (!::appGrid.isInitialized || !::allApps.isInitialized) return
        appGrid.removeAllViews()
        val filtered = allApps.filter { it.label.contains(query, true) || it.category.contains(query, true) }
        filtered.forEach { app ->
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(3), dp(8), dp(3), dp(8))
                isClickable = true
                isFocusable = true
                setOnClickListener { launchApp(app) }
            }
            val icon = ImageView(this).apply {
                setImageDrawable(app.icon)
                scaleType = ImageView.ScaleType.FIT_CENTER
                background = rounded(0xFF211D16.toInt(), 16, 0x557B6848)
                setPadding(dp(10), dp(10), dp(10), dp(10))
            }
            cell.addView(icon, LinearLayout.LayoutParams(dp(52), dp(52)))
            cell.addView(text(app.label, 9f, ivory).apply {
                gravity = Gravity.CENTER
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(-1, dp(32)).apply { topMargin = dp(5) })
            appGrid.addView(cell, GridLayout.LayoutParams().apply {
                width = 0
                height = dp(98)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            })
        }
        if (filtered.isEmpty()) {
            appGrid.addView(text("Aplikasi tidak ditemukan", 12f, muted).apply { gravity = Gravity.CENTER },
                GridLayout.LayoutParams().apply { width = -1; height = dp(70) })
        }
    }

    private fun launchApp(app: LaunchApp) {
        packageManager.getLaunchIntentForPackage(app.packageName)?.let { startActivity(it) }
    }

    // ---- Real Android home-screen widgets ----
    private fun pickWidget() {
        pendingWidgetId = appWidgetHost.allocateAppWidgetId()
        val pickIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId)
        }
        try {
            startActivityForResult(pickIntent, requestPickWidget)
        } catch (e: Exception) {
            appWidgetHost.deleteAppWidgetId(pendingWidgetId)
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            AlertDialog.Builder(this).setMessage("Pemilih widget Android tidak tersedia pada perangkat ini.")
                .setPositiveButton("OK", null).show()
        }
    }

    @Deprecated("Android's app-widget picker currently returns through Activity results")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == requestPickWidget) {
            if (resultCode != RESULT_OK) {
                discardPendingWidget()
                return
            }
            val id = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId)
                ?: pendingWidgetId
            pendingWidgetId = id
            val info = appWidgetManager.getAppWidgetInfo(id)
            if (info?.configure != null) {
                try {
                    val configIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                        component = info.configure
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    }
                    startActivityForResult(configIntent, requestConfigureWidget)
                } catch (_: Exception) { addWidgetToHome(id) }
            } else {
                addWidgetToHome(id)
            }
        } else if (requestCode == requestConfigureWidget) {
            if (resultCode == RESULT_OK) addWidgetToHome(pendingWidgetId) else discardPendingWidget()
        }
    }

    private fun discardPendingWidget() {
        if (pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            appWidgetHost.deleteAppWidgetId(pendingWidgetId)
        }
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private fun addWidgetToHome(widgetId: Int) {
        val info = appWidgetManager.getAppWidgetInfo(widgetId)
        if (info == null) {
            discardPendingWidget()
            return
        }
        attachWidget(widgetId, info)
        saveWidgetId(widgetId)
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private fun restoreWidgets() {
        val saved = getPreferences(MODE_PRIVATE).getString("home_widget_ids", "").orEmpty()
        saved.split(',').mapNotNull { it.toIntOrNull() }.forEach { id ->
            val info = appWidgetManager.getAppWidgetInfo(id)
            if (info != null) attachWidget(id, info)
        }
    }

    private fun attachWidget(widgetId: Int, info: AppWidgetProviderInfo) {
        if (!::widgetContainer.isInitialized) return
        if (widgetContainer.findViewWithTag<View>("widget-$widgetId") != null) return
        widgetContainer.findViewWithTag<View>("empty-widget-hint")?.let { widgetContainer.removeView(it) }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(9), dp(8), dp(9), dp(9))
            background = rounded(0xFF17140F.toInt(), 15, 0x667B6848)
            tag = "widget-$widgetId"
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val providerName = try { info.loadLabel(packageManager).toString() } catch (_: Exception) { "Android Widget" }
        header.addView(text(providerName.uppercase(Locale.getDefault()), 9f, gold, true), LinearLayout.LayoutParams(0, dp(30), 1f))
        header.addView(TextView(this).apply {
            text = "×"; textSize = 18f; setTextColor(muted); gravity = Gravity.CENTER
            setPadding(dp(10), 0, dp(10), 0)
            setOnClickListener { confirmRemoveWidget(widgetId, card) }
        }, LinearLayout.LayoutParams(dp(36), dp(30)))
        card.addView(header)

        val hostView: AppWidgetHostView = appWidgetHost.createView(this, widgetId, info)
        hostView.setAppWidget(widgetId, info)
        val requestedHeight = (info.minHeight.takeIf { it > 0 } ?: 130).coerceIn(90, 360)
        card.addView(hostView, LinearLayout.LayoutParams(-1, dp(requestedHeight)))
        widgetContainer.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(9)
        })
    }

    private fun confirmRemoveWidget(widgetId: Int, card: View) {
        AlertDialog.Builder(this)
            .setTitle("Hapus widget?")
            .setMessage("Widget akan dilepas dari homescreen AURUM.")
            .setNegativeButton("BATAL", null)
            .setPositiveButton("HAPUS") { _, _ ->
                widgetContainer.removeView(card)
                appWidgetHost.deleteAppWidgetId(widgetId)
                val ids = savedWidgetIds().filter { it != widgetId }
                getPreferences(MODE_PRIVATE).edit().putString("home_widget_ids", ids.joinToString(",")).apply()
                if (ids.isEmpty()) showEmptyWidgetHint()
            }.show()
    }

    private fun showEmptyWidgetHint() {
        if (widgetContainer.childCount == 0) {
            widgetContainer.addView(text("✧  Ruang widget premium Anda\nTambahkan jam, kalender, musik, cuaca, dan widget favorit.", 11f, muted).apply {
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(16), dp(12), dp(16))
                tag = "empty-widget-hint"
            }, LinearLayout.LayoutParams(-1, dp(88)))
        }
    }

    private fun savedWidgetIds(): List<Int> = getPreferences(MODE_PRIVATE)
        .getString("home_widget_ids", "").orEmpty()
        .split(',').mapNotNull { it.toIntOrNull() }

    private fun saveWidgetId(widgetId: Int) {
        val ids = (savedWidgetIds() + widgetId).distinct()
        getPreferences(MODE_PRIVATE).edit().putString("home_widget_ids", ids.joinToString(",")).apply()
    }
}
