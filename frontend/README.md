# Krikbuzz Live frontend

Mobile-first React app for the Krikbuzz Live Spring Boot API. It uses Vite, Axios, React Router, CSS, and the match WebSocket.

## Run locally

Start the backend on port `8080`, then run:

```powershell
cd frontend
npm install
npm run dev
```

The Vite development server proxies `/api` and `/ws` to `http://localhost:8080`.

For another API host, copy `.env.example` to `.env.local` and set `VITE_API_URL` and `VITE_WS_URL`. These values are public frontend URLs; never put API keys or secrets in `VITE_*` variables.

## Verify

```powershell
npm test
npm run build
```

The demo scoreboard reads India and Australia from the backend's `demo` match. Match information, predictions, leaderboard rows, chat messages, and AI answers come from the corresponding backend APIs. The backend does not currently expose chat history or admin match-creation/stop controls.
