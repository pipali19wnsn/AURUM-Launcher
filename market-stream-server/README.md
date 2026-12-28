# AURUM Market Stream Relay

This Node.js service keeps the Twelve Data API key on the server and relays tick messages to connected AURUM apps over WSS.

## Run
1. `cd market-stream-server`
2. `npm install`
3. Set environment variables from `.env.example` in your hosting provider (do not commit a real key).
4. `npm start`
5. Put your public TLS WebSocket URL in `InvestorStreamClient.STREAM_URL`, e.g. `wss://market.your-domain.tld/stream`.

## Important security before production
- Add HTTPS login/token exchange and validate short-lived JWTs in the `/stream` upgrade handler. Do not leave a paid feed openly accessible.
- Add client/subscription limits, abuse controls, monitoring, and per-user watchlists.
- Confirm market-data display and redistribution licenses. API access for personal development does not automatically grant redistribution rights.
- Keep `TWELVE_DATA_API_KEY` in hosting secrets, never in the mobile app or Git repository.

## Provider message flow
The relay subscribes to the symbols in `TWELVE_DATA_SYMBOLS`, receives provider price events and broadcasts a normalized message with `event`, `symbol`, `price`, `timestampMs` and optional `dayVolume`. The Android app stores the latest tick and refreshes its Investor Desk status, live wallpaper and widget display.
