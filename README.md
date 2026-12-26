
# Krikbuzz Live

Krikbuzz Live is a real-time cricket match application with a Spring Boot REST/WebSocket backend and a React/Vite frontend. It provides live scores, delivery commentary, fan predictions, a leaderboard, moderated chat, and database-grounded Ask the Match answers.

## Requirements

- Java 25 (LTS)
- Maven 3.9+
- Node.js 24+ and npm
- PostgreSQL 15+ (the application database)
- Redis 6+ (chat rate limiting)
- A Google Gemini API key for live chat moderation and AI commentary

The backend tests use H2 and mock the Redis/Gemini boundaries where appropriate. Running the application requires PostgreSQL. Chat submission requires Redis and Gemini to be available; requests fail closed if either moderation or rate limiting is unavailable.

## Database and environment configuration

Create a PostgreSQL database named `krikbuzz_db` (or choose another name and set `DATABASE_URL`):

```sql
CREATE DATABASE krikbuzz_db;
```

Set backend variables in the same PowerShell window used to start Spring Boot:

```powershell
$env:DATABASE_URL = "jdbc:postgresql://localhost:5432/krikbuzz_db"
$env:DATABASE_USERNAME = "postgres"
$env:DB_PASSWORD = "<your PostgreSQL password>"
$env:JWT_SECRET = "<a randomly generated secret of at least 32 bytes>"
$env:REDIS_URL = "redis://localhost:6379"
$env:FRONTEND_ORIGIN = "http://localhost:5173"
$env:GEMINI_API_KEY = "<your Gemini API key>"
```

Do not commit passwords, JWT secrets, or Gemini keys. Use environment variables or a secret manager; do not put secrets in frontend `VITE_*` variables.

| Variable | Required | Default / purpose |
|---|---:|---|
| `DATABASE_URL` | No | `jdbc:postgresql://localhost:5432/krikbuzz_db` |
| `DATABASE_USERNAME` | No | `postgres` |
| `DB_PASSWORD` | Yes | PostgreSQL password; deliberately has no source-code default |
| `JWT_SECRET` | Yes | Secret used to sign JWTs; use a random value of at least 32 bytes |
| `JWT_EXPIRATION_MS` | No | `3600000` (one hour) |
| `REDIS_URL` | No | `redis://localhost:6379` |
| `FRONTEND_ORIGIN` | No | `http://localhost:5173` |
| `MATCH_SIMULATION_ENABLED` | No | `true`; enables the automatic simulation scheduler |
| `MATCH_SIMULATION_INTERVAL_MS` | No | `3000` |
| `MATCH_OVERS_PER_INNINGS` | No | `20` |
| `GEMINI_API_KEY` | Required for live AI features | Empty by default; moderation fails closed when unavailable |
| `GEMINI_MODEL` | No | `gemini-2.5-flash` |
| `GEMINI_API_BASE_URL` | No | Google Generative Language API v1beta URL |
| `VITE_API_URL` | No | Frontend REST base URL; local development defaults to the Vite `/api` proxy |
| `VITE_WS_URL` | No | Frontend WebSocket URL; local development defaults to the Vite `/ws` proxy |
| `PLAYWRIGHT_BASE_URL` | No | E2E base URL; defaults to `http://localhost:5173` |

Spring Boot creates/updates tables using Hibernate `ddl-auto=update`. Back up the database before deploying schema changes to production.

## Start the backend

Start PostgreSQL and Redis, set the environment variables above, then run:

```powershell
mvn spring-boot:run
```

The API listens on `http://localhost:8080`. Check database connectivity and application status at `GET /api/health`.

The demo match is keyed as `demo` (India vs Australia). New demo records are enabled for automatic delivery simulation; `MATCH_SIMULATION_ENABLED=false` disables the scheduler. The protected simulation endpoint can also enable simulation for a match.

## Start the frontend

In another PowerShell window:

```powershell
cd frontend
npm ci
npm run dev
```

Open `http://localhost:5173`. Vite proxies `/api` and `/ws` to `http://localhost:8080`. To use another backend, copy `frontend/.env.example` to `frontend/.env.local`, configure `VITE_API_URL` and `VITE_WS_URL`, and set the backend's `FRONTEND_ORIGIN` to the frontend origin. `VITE_*` values are public.

## Production deployment

The existing application uses React on Vercel and Spring Boot with PostgreSQL on Render. Do not commit `.env` files or credentials.

### 1. Prepare GitHub

Review the files that will be committed, then push only after approval:

```powershell
git status
git add .gitignore frontend/.gitignore frontend/vercel.json pom.xml system.properties src/main/resources/application.properties README.md .env.example
git diff --cached --stat
git diff --cached
git commit -m "Prepare existing app for cloud deployment"
git push origin main
```

If the repository's default branch has another name, replace `main` with that branch name. Do not use `git add .` until secret and build-output checks have passed.

### 2. Create PostgreSQL on Render

1. Sign in to Render and choose **New > PostgreSQL**.
2. Create the database and wait until it is available.
3. Copy the database's internal host, port, database name, username, and password.
4. Use a JDBC URL for the Spring service:

```text
jdbc:postgresql://<internal-host>:5432/<database-name>
```

If Render supplies `postgresql://user:password@host:5432/db`, keep `<host>`, `<database-name>`, username, and password separate and use the JDBC form above. Prefer the internal connection values for the Render backend.

### 3. Create the Spring Boot service on Render

1. Choose **New > Web Service** and connect the GitHub repository.
2. Set the root directory to the repository root.
3. Use Maven or Java native build settings:

```text
Build Command: mvn clean package -DskipTests
Start Command: java -jar target/krikbuzz-live-0.1.0-SNAPSHOT.jar
Health Check Path: /api/health
```

4. Set these environment variables in Render:

| Variable | Value |
|---|---|
| `DATABASE_URL` | `jdbc:postgresql://<internal-host>:5432/<database-name>` |
| `DATABASE_USERNAME` | Render PostgreSQL username |
| `DB_PASSWORD` | Render PostgreSQL password |
| `JWT_SECRET` | Generate a random secret of at least 32 bytes in Render |
| `FRONTEND_ORIGIN` | The final Vercel URL, for example `https://your-project.vercel.app` |
| `REDIS_URL` | Internal Redis URL, when Redis is enabled |
| `GEMINI_API_KEY` | Gemini API key, only if live AI chat features are required |
| `MATCH_SIMULATION_ENABLED` | `true` |

The backend never needs the database credentials in source code. Add a Redis service if chat moderation and rate limiting must remain fully available; the application deliberately fails closed when Redis or Gemini moderation is unavailable.

After deployment, verify:

```text
https://<render-service>.onrender.com/api/health
```

### 4. Deploy the React frontend on Vercel

1. Import the same GitHub repository in Vercel.
2. Set **Root Directory** to `frontend`.
3. Framework preset: **Vite**.
4. Build command: `npm run build`.
5. Output directory: `dist`.
6. Add these Vercel environment variables:

| Variable | Value |
|---|---|
| `VITE_API_URL` | `https://<render-service>.onrender.com/api` |
| `VITE_WS_URL` | `wss://<render-service>.onrender.com/ws` |

Deploy and copy the resulting `https://*.vercel.app` URL.

### 5. Connect CORS and WebSockets

Set Render's `FRONTEND_ORIGIN` to the exact Vercel URL, then redeploy the backend. The REST API and WebSocket endpoint use the same Render origin. Never put the Gemini key or database password in a `VITE_*` variable.

### 6. Public verification

Test these through the Vercel URL:

1. Open the home page and confirm live matches load.
2. Check `GET /api/health` through the Render URL.
3. Sign up and log in.
4. Open a match and verify ball updates and WebSocket connection.
5. Submit a prediction.
6. Test chat and the Ask Match feature when Redis/Gemini are configured.
7. Run `npm run build`, `npm run lint`, `npm test`, and `mvn test` before publishing source changes.

## API reference

All API responses are JSON. Protected endpoints require `Authorization: Bearer <accessToken>`. Common errors include timestamp, HTTP status, message, request path, and validation details.

| Method and path | Access | Success / behavior |
|---|---|---|
| `GET /api/health` | Public | `200`; reports service and database status |
| `POST /api/auth/signup` | Public | `201`; creates a FAN and returns a JWT auth response |
| `POST /api/auth/login` | Public | `200`; returns a JWT auth response; invalid credentials return `401` |
| `GET /api/matches` | Public | `200`; match summaries with teams, status, innings, score, overs, run rate, and sequence |
| `GET /api/matches/{id}/balls?since={sequence}` | Public | `200`; deliveries after the given sequence (default `0`) |
| `POST /api/matches/{id}/simulate` | ADMIN | `200`; enables simulation for the match |
| `POST /api/matches/{id}/predictions` | FAN | `201`; submits one next-over prediction |
| `GET /api/matches/{id}/leaderboard` | Public | `200`; entries ordered by points and rank |
| `POST /api/matches/{id}/chat` | FAN | `201`; persists and broadcasts an accepted message; `422` for moderation rejection, `429` for rate limit |
| `POST /api/matches/{id}/ask` | Authenticated | `200`; returns a database-grounded answer; unsupported questions are refused |

Example request bodies:

```json
{"email":"fan@example.com","username":"boundaryfan","password":"a-strong-password"}
```

The signup and login response shape is:

```json
{
  "accessToken": "<JWT>",
  "tokenType": "Bearer",
  "expiresInSeconds": 3600,
  "user": {
    "id": "<UUID>",
    "email": "fan@example.com",
    "username": "boundaryfan",
    "role": "FAN"
  }
}
```

Other request bodies:

```json
{"runsBucket":"0-5"}
{"message":"Great over!"}
{"question":"Who is the top scorer?"}
```

Valid prediction buckets are `0-5`, `6-10`, and `11+`. Duplicate predictions for a user, match, innings, and over are rejected; an over locks when its first delivery starts.

### WebSocket events

Connect to `/ws?matchId=demo&since=0`. The `since` value is the last received delivery sequence; the server replays later deliveries in order before live updates. Events have these shapes:

```json
{"type":"ball","seq":12,"ball":{"sequence":12,"innings":1,"over":1,"ball":1,"runsScored":4,"extras":0,"wicket":false,"commentary":"FOUR!"}}
{"type":"commentary","seq":12,"commentary":"A crisp drive races away."}
{"type":"chat","message":{"id":"<UUID>","matchId":"demo","username":"boundaryfan","message":"Great over!","createdAt":"<timestamp>"}}
```

## Roles and feature behavior

- Signup creates FAN accounts; ADMIN accounts must be provisioned outside the public signup API.
- Match and leaderboard reads are public. Prediction and chat submissions require FAN. Simulation requires ADMIN. Ask the Match requires authentication.
- A correct prediction earns 10 points, an adjacent bucket earns 3, and an incorrect bucket earns 0.
- Chat permits at most five messages per user per ten seconds through Redis. Gemini moderation is fail-closed; rejected messages are not saved or broadcast.
- AI commentary is generated asynchronously from stored delivery data and does not delay score persistence or ball broadcasts.
- Ask the Match uses Gemini only to classify supported question intent; reported statistics are calculated from PostgreSQL delivery records. It refuses unsupported questions.
- The backend does not currently expose chat-history, admin match-creation, or simulation-stop endpoints.

## Tests and quality checks

Backend unit and integration tests:

```powershell
mvn clean verify
```

Frontend tests, production build, and lint:

```powershell
cd frontend
npm test
npm run build
npm run lint
```

Browser end-to-end checks require the backend and Vite development server to be running:

```powershell
cd frontend
npx playwright install chromium
npm run test:e2e
```

The E2E suite checks the backend-provided match data, live scoreboard/WebSocket connection and mobile layout, anonymous route protection, and invalid-login handling. The integration tests cover signup/login, JWT and role enforcement, stored delivery sequencing and score calculations, prediction locking/scoring/leaderboard, chat moderation and rate-limit decisions, asynchronous commentary, Ask grounding, and WebSocket broadcast/replay. Tests that require live Redis or a live Gemini key should be run with those services configured; mock-based tests do not certify external provider availability.
=======
# Krikbuzz-Live

