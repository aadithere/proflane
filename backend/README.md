# Proflane API

Bun + Supabase Postgres backend for the Proflane Android app. No npm dependencies:
Bun has a built-in Postgres client (`Bun.SQL`).

```bash
cd backend
bun run src/server.ts        # http://localhost:8787
bash scripts/smoke.sh        # end-to-end check of every endpoint
```

The Android app talks to `http://10.0.2.2:8787` (the emulator route to this machine).
Set `PORT` or `HOST` to change that.

## Database

The API uses the Supabase project `proflane` (`aseykjnciaapbeskteck`, region
`ap-south-1`). Settings live in `backend/.env`, which is not committed:

```bash
PGHOST=aws-0-ap-south-1.pooler.supabase.com
PGPORT=5432
PGUSER=postgres.aseykjnciaapbeskteck
PGPASSWORD=...
PGDATABASE=postgres
```

Start the API from the `backend` folder so Bun loads that file. On start the API
creates the tables if they are missing (`ensureSchema` in `src/db.ts`), seeds the demo
listings and plates, and turns on row level security with no policies. Only the
Postgres role can read the tables; the public anon key cannot.

## Hosted API

The API runs on Vercel at https://proflane-api.vercel.app. `api/server.ts` serves the
router in `src/app.ts` as one function, and `vercel.json` sets the Bun runtime and
sends `/health` and `/api/*` to it. The database settings are project environment
variables in Vercel, not files.

To deploy a change:

```bash
bun x vercel deploy --prod
```

## Host it elsewhere (Render or another container host)

The API is a normal long-running HTTP server and `backend/Dockerfile` builds it.
Any container host works. Render is the shortest path:

1. Push this repo to GitHub.
2. In Render, choose **New > Blueprint** and pick the repo. `render.yaml` defines the
   `proflane-api` service, the Dockerfile path and the health check `/health`.
3. Render asks for `PGPASSWORD`. Paste the Supabase database password.
4. When the service is live, open `https://<service>.onrender.com/health`.

Then build the app against that URL:

```bash
./gradlew :app:assembleRelease -Pproflane.apiBase=https://<service>.onrender.com
```

The free Render plan sleeps after 15 minutes with no traffic. The first request after
that takes about a minute to wake up.

## What is real and what is generated

| Part | Source |
| --- | --- |
| VIN validity + ISO 3779 check digit | Real, computed in `src/vin.ts` |
| Make, model, year, body, engine, drive, plant | Real, NHTSA vPIC (`DecodeVinValuesExtended`), cached in Postgres |
| Open recalls | Real, NHTSA recalls API (`/api/vehicles/:vin/recalls`), cached in Postgres |
| History, condition, cost rows, score | Generated from the VIN (stable per car). `report.synthetic = true` |
| Plate → VIN | Postgres registry (`plates` table) + optional vendor API (`PLATE_LOOKUP_URL`) |
| Photo reading (VIN/plate/shape) | Demo unless `VISION_API_KEY` is set |
| Body damage boxes, paint marks | Vision model when `VISION_API_KEY` is set, demo generator otherwise |
| Lighting score for a body photo | Real, measured from the uploaded pixels (`src/image.ts`) |

### Vision provider

Set these to read real photos instead of the demo answer:

```bash
VISION_API_KEY=...            # OpenAI-compatible key
VISION_URL=https://api.openai.com/v1/chat/completions   # optional
VISION_MODEL=gpt-4o-mini      # optional
```

Without a key the scan endpoints return a deterministic result keyed to the uploaded
photo, marked `"provider": "demo"`, so the app flow runs end to end.

### Plate provider

A plate is not a public fact. The registry in the `plates` table holds every pair the
server knows: the seeded demo plates, pairs read by a scan, and pairs added by hand
with `POST /api/plates`. For a real lookup set:

```bash
PLATE_LOOKUP_URL=https://api.example.com/v1/plates/{plate}?state={region}
PLATE_API_KEY=...             # sent as a bearer token by default
PLATE_AUTH_STYLE=query        # optional: send the key as x-api-key instead
PLATE_DEFAULT_REGION=CA       # optional: used when {region} is empty
```

`{plate}` and `{region}` are replaced in the URL. The answer may be flat
(`{"vin":"..."}`) or nested (`{"data":{"vin":"..."}}`). A hit is written back to the
registry, so the next lookup of that plate is local.

## AI body inspection

`GET /api/inspect/guide` gives the camera rules: six panels, lighting rules, what to
avoid, and how to read paint repair. `POST /api/inspect` takes one photo per panel:

```bash
curl -X POST http://127.0.0.1:8787/api/inspect \
  -H "authorization: Bearer $TOKEN" \
  -F vin=JM3KFBCM5M0148291 -F panel=Front -F image=@photo.jpg
```

It returns `defects[]` (type, severity, confidence, note, normalised `box`),
`paint` (factory match percent and repaint/overspray/blend findings), `lighting`
(score, level, issues, advice) and a body `score`. The light score is measured from
the pixels: brightness, contrast, glare and crushed shadow. A photo below 55 is
flagged `retake: true`.

## Endpoints

| Method | Path | Notes |
| --- | --- | --- |
| GET | `/health` | Liveness |
| POST | `/api/auth/signup` | `{name,email,password}` → `{token,user}` |
| POST | `/api/auth/login` | `{email,password}` → `{token,user}` |
| POST | `/api/auth/oauth` | `{provider:"apple"\|"google"}` demo session |
| POST | `/api/auth/signout` | Deletes the bearer token |
| GET | `/api/me` | Current user |
| POST | `/api/vin/verify` | `{query:"17-digit VIN or plate"}` → `{vin,checkDigitValid,report}` |
| POST | `/api/vin/check` | Offline VIN format + check digit |
| GET | `/api/vehicles/:vin` | Full report |
| GET | `/api/vehicles/:vin/recalls` | Real NHTSA recalls for that make, model and year |
| GET | `/api/vehicles/:vin/inspections` | Body inspections for that VIN (this user) |
| GET | `/api/inspect/guide` | Lighting and panel instructions |
| POST | `/api/inspect` | multipart: `vin`, `panel`, `image` → `{inspection}` |
| GET | `/api/inspections/:id` | One stored inspection |
| GET | `/api/plates` | Registry contents |
| POST | `/api/plates` | Link a plate to a VIN: `{plate,vin,region}` |
| GET | `/api/plates/:plate` | Plate → VIN + report; 404 when unknown |
| POST | `/api/scans` | Start a 360 scan → `{scan}` |
| POST | `/api/scans/:id/steps` | multipart: `step=shape\|vin\|plate`, `image=@photo.jpg` |
| GET | `/api/scans/:id` | Scan state; the report appears when all 3 steps pass |
| GET | `/api/marketplace` | Seeded inventory |
| GET/POST | `/api/saved` | List / add `{vin}` |
| DELETE | `/api/saved/:vin` | Remove |

All `/api` routes except auth and marketplace need `authorization: Bearer <token>`.

## Data

Tables in Supabase: `users`, `sessions`, `listings`, `reports` (decode + report cache),
`saved`, `scans`, `plates`, `inspections`.
Passwords are hashed with argon2id (`Bun.password`). To reset the data, drop these
tables in the Supabase SQL editor; the API creates them again on the next start.

`src/report.ts` has `REPORT_VERSION`: bump it to rebuild cached reports after a change.
