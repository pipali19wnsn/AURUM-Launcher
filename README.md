# AURUM — Theme Universe + Investor Edition

A native Android launcher starter in Kotlin. This revision expands the visual Theme Store beyond dark luxury and adds an investor dashboard plus a dedicated investor home-screen widget.

## Theme Universe

Built-in preview catalog covers a diverse set of styles:
- Nature, anime, pastel, manga, minimalist and editorial themes.
- AMOLED, glassmorphism, liquid glass, gradient and live-wallpaper concepts.
- Gaming, esports, space, automotive, travel, seasonal and sports themes.
- Productivity themes and a dedicated Investor collection (Market Terminal, Bullion Investor, Blue Chip).

Selecting a built-in theme applies its basic palette (accent, background, surface, text) to the AURUM launcher. The sample pack list contains preview definitions, not thousands of downloadable image/video assets. The Theme Store is built for a remote catalog with server pagination, category filters and search so a real backend can serve 1,000+ themes. The `total: 1248` in `catalog/themes-response.example.json` is an illustrative API sample only; replace it with the actual published catalog count.

### Theme catalog API

Configure `CATALOG_URL` in `ThemeStoreActivity.kt` to an HTTPS endpoint:

`GET /api/themes?page=1&limit=30&category=Investor&query=market`

Expected response:

```json
{
  "page": 1,
  "limit": 30,
  "total": 1248,
  "has_more": true,
  "themes": [
    {
      "id": "market-terminal",
      "name": "Market Terminal",
      "category": "Investor",
      "description": "Trading desk • emerald gain accents",
      "type": "static",
      "icon": "▥",
      "accent": "#39D49A",
      "background": "#07120F",
      "surface": "#142820",
      "text": "#E9FFF4",
      "preview_url": "https://cdn.example.com/theme/preview.webp",
      "pack_url": "https://cdn.example.com/theme/pack.zip"
    }
  ]
}
```

Current app displays remote theme metadata and can apply the palette fields. Full asset-pack download/installation, preview image loading, live-wallpaper installation, licensing and moderation still need a production backend and safe pack installer. Treat downloaded packs as declarative assets only; never execute code from a theme pack. Validate HTTPS, file size, MIME type, SHA-256 hash and publisher signature.

## Investor Edition

- Dedicated **Investor Desk** screen.
- **AURUM Investor Snapshot** home-screen widget, selectable from Android's widget picker.
- IDX Composite/IHSG overview, market status, timestamp, sparkline, stock watchlist and optional portfolio summary.
- Smart Folder category **Investasi** for detected stock, trading, broker and investment apps.
- Widget refresh interval is configured at 30 minutes by Android's AppWidget provider. Exact update timing is controlled by Android; it is not a tick-by-tick trading terminal.

### Market data integration

Configure `MARKET_SUMMARY_URL` in `InvestorMarketData.kt` to an HTTPS backend:

`GET /api/market/summary`

Response schema is shown in `catalog/market-summary-response.example.json`. The app uses the first index in `indices`, the `watchlist`, optional `portfolio`, `marketStatus`, `asOf` and optional `sparkline`.

**Important:** Until this endpoint is configured, the dashboard and widget show prominently labelled `DEMO DATA`. The sample values are illustrative and are not current stock quotes. The app does not connect to a stock exchange directly. Use a licensed/authorized data provider and confirm the provider's redistribution, attribution, latency and display requirements. Keep provider API keys on your backend; never embed secrets in the APK. The provider's `asOf` timestamp should be shown so users can assess data freshness.

AURUM is a monitoring interface, not a broker, order execution platform, investment recommendation service or guarantee of performance.

## Existing launcher features

- Android HOME launcher activity.
- App search and automatic folders including Social & Chat, Google, Entertainment, Photo & Creative, Productivity, Shopping & Finance, **Investasi**, Games, Navigation & Travel and Other.
- Android AppWidgetHost to add widgets from installed apps.
- AURUM Signature Clock widget.
- Starter Live WallpaperService.
- Dark/light/multicolor theme palette foundation for launcher surfaces and accent colors.

## Build APK with GitHub Actions

1. Create a GitHub repository.
2. Upload the contents of this project folder to the repository root.
3. Push to `main` or `master`, or open **Actions → Build AURUM Android APK → Run workflow**.
4. When the run succeeds, download the `AURUM-premium-debug-apk` artifact.

The workflow installs JDK 17, Gradle 8.9 and Android SDK platform/build tools 35, then runs `gradle assembleDebug`. It builds a debug APK. For production distribution, configure a release build type and signing secrets in GitHub Actions. Never commit keystores or passwords.

## Android platform limitations

A third-party launcher can theme its own home screen, launcher app drawer, folders, widgets it owns, selected launcher palette and wallpaper. It cannot universally restyle the internals of unrelated apps, system Settings, notification shade, lock screen or status bars owned by other apps. Those surfaces require supported OEM theme APIs, or device-specific system modification such as root/custom ROM; compatibility varies by manufacturer and Android version.

A normal launcher cannot promise every theme to work on every Android device. Theme assets must be adapted to supported screen sizes, Android versions and live-wallpaper capabilities.


## AURUM 4.0 — Static + Live Wallpaper and tick-stream integration

### Wallpaper Atelier
- Open `WALLPAPER` from the launcher.
- Apply static nature, sakura pastel, linen minimal, cosmic, and Investor wallpapers (Investor Terminal, Bull & Bear, Market Depth, Blue Chip) to the home/lock screen.
- Preview and apply three Investor Live Wallpaper variants: Emerald, Bull & Bear, and Aurora Market. They draw animated market grids, a moving chart, candlesticks and the latest ticker received from the configured stream.
- The live wallpaper opens the Android system wallpaper preview; the user must confirm the selection.

### Real-time streaming architecture
The Android client connects only to your HTTPS/WSS backend. The backend example is in `market-stream-server/` and relays Twelve Data price events. Configure `STREAM_URL` in `InvestorStreamClient.kt` after deploying the relay. Keep `TWELVE_DATA_API_KEY` in the server's environment, never in the APK or source repository.

The sample relay defaults to `AAPL,MSFT,NVDA,BTC/USD` for demonstration. Symbols and realtime entitlements vary by provider plan and exchange. Twelve Data's current WebSocket FAQ says full WebSocket access requires at least the Pro (individual) or Venture (business) plan; lower tiers can test selected trial symbols. The Basic plan's 800 daily REST credits and 8 trial WS credits do not imply unrestricted streaming. The Basic business plan is for API evaluation and is not licensed for commercial use. If AURUM displays data to users/customers or the public, Twelve Data says a business plan is required; external display and redistribution have separate terms/approvals, especially for markets outside the U.S. In particular, Twelve Data's exchange listing currently marks Indonesia Stock Exchange (XIDX) as End-of-Day coverage; it should not be used to claim second-by-second IDX prices. For real-time IDX data, contract for licensed live market data from IDX or an authorized redistributor. Twelve Data WebSocket streams prices when a new event is available; it is not a promise of a new trade every second.

### Refresh and Android limits
- Investor Desk can display each WebSocket tick while the activity is visible and connected.
- Investor Live Wallpaper animates at up to 30 frames per second while visible, and plots the last received tick history for the selected symbol. If no stream data has arrived yet, its moving visual is decorative and the screen shows that the feed is not connected. Animation frames do not imply new market prices.
- The home-screen Investor widget also receives event-driven refresh requests, but Android widget hosts and battery policies may throttle them. Android's periodic `updatePeriodMillis` is not delivered more often than once every 30 minutes. Therefore a per-second guarantee cannot be made for widgets across Android devices.
- Data timestamps and connection status are surfaced so a stale feed is not confused with current data.

### Data provider notes checked 29 December 2026
- Twelve Data documents WebSocket `/quotes/price` tick streaming and notes that each new exchange price event is sent to the client. See https://twelvedata.com/docs/websocket/websocket-getting-started.
- Twelve Data's WebSocket FAQ says full streaming access begins at Pro (individual) / Venture (business); the Basic plans provide trial symbols only. The business pricing page says Basic is evaluation-only and commercial app display needs a business plan; non-U.S. data needs additional approval and redistribution needs a separate agreement. Check exact entitlements before selecting a plan.
- Twelve Data's exchange coverage page lists Indonesia Stock Exchange (XIDX) as EOD. For licensed real-time IDX data, use IDX's official Data Services or an authorized redistributor. IDX currently lists updated licensing/catalog terms effective 1 January 2027; review those terms before commercial launch.
- IDX's own Data Services lists real-time, delayed, end-of-day and log-data products; use an appropriately licensed feed for public display/redistribution.
- Android AppWidget periodic updates have a 30-minute minimum. See https://developer.android.com/reference/android/appwidget/AppWidgetProviderInfo.

This is an integration starter, not a market-data subscription. API keys, hosting, licensing, redistributor entitlement, and watchlist configuration are supplied by the project operator.
