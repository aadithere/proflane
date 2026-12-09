# Proflane

Used-car inspection app. The Android app (Kotlin + Jetpack Compose) scans a car with a
360 walkaround, a VIN or a license plate, and the Bun backend returns a report with
NHTSA data and AI body-damage marks.

## What is in this repo

| Folder | What it holds |
| --- | --- |
| `ProflaneAndroid/` | The Android app, built from the 11 HTML designs. |
| `backend/` | Bun API on port 8787, with data in Supabase Postgres (auth, 360 scan, VIN, plate, body inspection, marketplace, saved). |
| `proflane_*/` | The original HTML design references. |

Backend details, endpoints and environment variables: [`backend/README.md`](backend/README.md).

## Run the backend

```bash
cd backend
bun install      # no dependencies, but creates the lockfile entry
bun run src/server.ts
```

The API listens on http://localhost:8787. Check it with `GET /health`.

The database is Supabase Postgres. Set `PGHOST`, `PGPORT`, `PGUSER`, `PGPASSWORD` and
`PGDATABASE` in `backend/.env` (see `backend/README.md`). The API creates its tables on
start.

The API is also hosted on Vercel at https://proflane-api.vercel.app. The same code runs
there as one function (`api/server.ts`), so the app needs no server of yours.

Optional keys:

- `VISION_API_KEY` - OpenAI-compatible vision key. Without it the body scan runs in demo mode.
- `PLATE_LOOKUP_URL` + `PLATE_API_KEY` - vendor plate-to-VIN lookup. Without them only the local plate table answers.

Test every endpoint:

```bash
cd backend && bash scripts/smoke.sh
```

## Build the app

```bash
cd ProflaneAndroid
./gradlew :app:assembleDebug     # debug APK
./gradlew :app:assembleRelease   # signed release APK -> app/build/outputs/apk/release/
```

The app reads its API address from `API_BASE`. The default is the hosted API
`https://proflane-api.vercel.app`. Point it at a local server at build time:

```bash
./gradlew :app:assembleRelease -Pproflane.apiBase=http://10.0.2.2:8787
```

`10.0.2.2` is the emulator's route to your machine.

The release build is signed with the local upload key `app/proflane-release.jks`
(password `proflane`). Make your own key before you publish to Google Play.
