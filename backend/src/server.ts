import {
  HttpError,
  me,
  signIn,
  signInWithProvider,
  signOut,
  signUp,
  userForToken,
  type User,
} from "./auth";
import { db, ensureSchema, listingFor, marketplace, now, seedListings, type Listing } from "./db";
import { buildReport } from "./report";
import { createScan, getScan, runStep, verifyQuery, type ScanStep } from "./scan";
import { decodeVin, fetchRecalls, inspectVin } from "./vin";
import { BODY_GUIDE, getInspection, inspectBody, inspectionHistory } from "./body";
import { allPlates, learnPlate, plateCount, requirePlate, seedPlates } from "./plates";

const PORT = Number(process.env.PORT ?? 8787);
const HOST = process.env.HOST ?? "0.0.0.0";

await ensureSchema();
await seedListings();
await seedPlates();

const CORS = {
  "access-control-allow-origin": "*",
  "access-control-allow-headers": "content-type,authorization",
  "access-control-allow-methods": "GET,POST,DELETE,OPTIONS",
  "access-control-max-age": "86400",
};

function json(data: unknown, status = 200): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "content-type": "application/json; charset=utf-8", ...CORS },
  });
}

function tokenOf(req: Request): string | null {
  const header = req.headers.get("authorization") ?? "";
  const match = /^Bearer\s+(.+)$/i.exec(header.trim());
  return match ? match[1] : null;
}

async function requireUser(req: Request): Promise<User> {
  const user = await userForToken(tokenOf(req));
  if (!user) throw new HttpError(401, "Sign in to continue.");
  return user;
}

async function body(req: Request): Promise<Record<string, unknown>> {
  try {
    const parsed = await req.json();
    return typeof parsed === "object" && parsed !== null ? (parsed as Record<string, unknown>) : {};
  } catch {
    return {};
  }
}

async function listingSummary(listing: Listing) {
  const payload = (await db.query("SELECT payload FROM reports WHERE vin = ?1").get(listing.vin)) as
    | { payload: string }
    | null;
  const report = payload
    ? (JSON.parse(payload.payload).report as Awaited<ReturnType<typeof buildReport>>)
    : null;
  return {
    vin: listing.vin,
    name: report?.name ?? listing.vin,
    price: listing.price,
    priceLabel: `$${listing.price.toLocaleString("en-US")}`,
    miles: listing.mileage,
    milesLabel: `${listing.mileage.toLocaleString("en-US")} mi`,
    score: report?.score ?? 0,
    status: report?.status ?? listing.status,
    recentNote: listing.recent_note,
    threeYearCost: report?.threeYearCostLabel ?? "",
    imageKey: listing.image_key,
    seller: listing.seller,
  };
}

async function savedList(user: User) {
  const rows = (await db
    .query("SELECT vin FROM saved WHERE user_id = ?1 ORDER BY created_at DESC")
    .all(user.id)) as { vin: string }[];
  const out = [];
  for (const row of rows) {
    const listing = await listingFor(row.vin);
    if (listing) {
      out.push(await listingSummary(listing));
      continue;
    }
    const decode = await decodeVin(row.vin);
    const report = await buildReport(decode);
    out.push({
      vin: report.vin,
      name: report.name,
      price: report.price,
      priceLabel: report.priceLabel,
      miles: report.miles,
      milesLabel: report.milesLabel,
      score: report.score,
      status: report.status,
      recentNote: report.recentNote,
      threeYearCost: report.threeYearCostLabel,
      imageKey: report.imageKey,
      seller: "",
    });
  }
  return out;
}

const server = Bun.serve({
  port: PORT,
  hostname: HOST,
  async fetch(req) {
    const url = new URL(req.url);
    const path = url.pathname.replace(/\/+$/, "") || "/";

    if (req.method === "OPTIONS") return new Response(null, { status: 204, headers: CORS });

    try {
      // --- health
      if (path === "/health" && req.method === "GET") {
        return json({
          ok: true,
          service: "proflane-api",
          time: now(),
          database: "supabase",
          plates: await plateCount(),
          vision: Boolean(process.env.VISION_API_KEY),
          plateProvider: Boolean(process.env.PLATE_LOOKUP_URL),
        });
      }

      // --- auth
      if (path === "/api/auth/signup" && req.method === "POST") {
        const data = await body(req);
        const result = await signUp({
          name: String(data.name ?? ""),
          email: String(data.email ?? ""),
          password: String(data.password ?? ""),
        });
        return json(result, 201);
      }

      if (path === "/api/auth/login" && req.method === "POST") {
        const data = await body(req);
        const result = await signIn({
          email: String(data.email ?? ""),
          password: String(data.password ?? ""),
        });
        return json(result);
      }

      if (path === "/api/auth/oauth" && req.method === "POST") {
        const data = await body(req);
        const provider = String(data.provider ?? "google").toLowerCase();
        return json(await signInWithProvider(provider === "apple" ? "apple" : "google"));
      }

      if (path === "/api/auth/signout" && req.method === "POST") {
        await signOut(tokenOf(req));
        return json({ ok: true });
      }

      if (path === "/api/me" && req.method === "GET") {
        return json({ user: me(await requireUser(req)) });
      }

      // --- VIN / plate verification
      if (path === "/api/vin/verify" && req.method === "POST") {
        await requireUser(req);
        const data = await body(req);
        const result = await verifyQuery(String(data.query ?? ""));
        return json(result);
      }

      if (path === "/api/vin/check" && req.method === "POST") {
        const data = await body(req);
        return json(inspectVin(String(data.vin ?? "")));
      }

      const vinReport = /^\/api\/vehicles\/([A-Za-z0-9]+)\/report$/.exec(path);
      if (vinReport && req.method === "GET") {
        await requireUser(req);
        const decode = await decodeVin(vinReport[1].toUpperCase());
        return json({ report: await buildReport(decode) });
      }

      // --- plate registry and lookup
      if (path === "/api/plates" && req.method === "GET") {
        return json({
          plates: await allPlates(),
          provider: process.env.PLATE_LOOKUP_URL ? "configured" : "none",
        });
      }

      if (path === "/api/plates" && req.method === "POST") {
        await requireUser(req);
        const data = await body(req);
        const plate = String(data.plate ?? "");
        const vin = inspectVin(String(data.vin ?? "")).vin;
        if (plate.replace(/[^A-Za-z0-9]/g, "").length < 2) {
          throw new HttpError(400, "Enter a plate with 2 to 8 letters and digits.");
        }
        if (vin.length !== 17) throw new HttpError(400, "Enter a 17-character VIN.");
        await learnPlate(plate, vin, "manual", String(data.region ?? ""), 1);
        return json({ plate, vin, source: "manual" }, 201);
      }

      const platePath = /^\/api\/plates\/([A-Za-z0-9-]+)$/.exec(path);
      if (platePath && req.method === "GET") {
        await requireUser(req);
        const region = url.searchParams.get("state") ?? "";
        const found = await requirePlate(platePath[1], region);
        const decode = await decodeVin(found.vin);
        return json({ ...found, report: await buildReport(decode) });
      }

      // --- AI body inspection
      if (path === "/api/inspect/guide" && req.method === "GET") {
        return json({
          guide: BODY_GUIDE,
          visionProvider: Boolean(process.env.VISION_API_KEY),
        });
      }

      if (path === "/api/inspect" && req.method === "POST") {
        const user = await requireUser(req);
        const form = await req.formData();
        const vin = inspectVin(String(form.get("vin") ?? "")).vin;
        if (vin.length !== 17) throw new HttpError(400, "Enter a 17-character VIN before the body scan.");
        const panel = String(form.get("panel") ?? "Front");
        const file = form.get("image");
        if (!(file instanceof Blob)) throw new HttpError(400, "Send a photo of the panel.");
        const bytes = new Uint8Array(await file.arrayBuffer());
        if (bytes.length < 128) throw new HttpError(400, "Send a photo of the panel.");
        const inspection = await inspectBody(user.id, vin, panel, bytes);
        return json({ inspection }, 201);
      }

      const inspectionPath = /^\/api\/inspections\/([A-Za-z0-9_-]+)$/.exec(path);
      if (inspectionPath && req.method === "GET") {
        const user = await requireUser(req);
        return json({ inspection: await getInspection(inspectionPath[1], user.id) });
      }

      const historyPath = /^\/api\/vehicles\/([A-Za-z0-9]+)\/inspections$/.exec(path);
      if (historyPath && req.method === "GET") {
        const user = await requireUser(req);
        return json({ inspections: await inspectionHistory(historyPath[1], user.id) });
      }

      const recallPath = /^\/api\/vehicles\/([A-Za-z0-9]+)\/recalls$/.exec(path);
      if (recallPath && req.method === "GET") {
        await requireUser(req);
        const decode = await decodeVin(recallPath[1].toUpperCase());
        return json({ vin: decode.vin, ...(await fetchRecalls(decode)) });
      }

      // --- 360 scan
      if (path === "/api/scans" && req.method === "POST") {
        const user = await requireUser(req);
        return json({ scan: await createScan(user.id) }, 201);
      }

      const scanPath = /^\/api\/scans\/([A-Za-z0-9_-]+)(\/steps)?$/.exec(path);
      if (scanPath) {
        const user = await requireUser(req);
        const scanId = scanPath[1];
        if (scanPath[2] && req.method === "POST") {
          const form = await req.formData();
          const step = String(form.get("step") ?? "") as ScanStep;
          if (!["shape", "vin", "plate"].includes(step)) {
            throw new HttpError(400, "step must be shape, vin or plate.");
          }
          const file = form.get("image");
          let bytes: Uint8Array | null = null;
          if (file instanceof Blob) bytes = new Uint8Array(await file.arrayBuffer());
          const scan = await runStep(scanId, user.id, step, bytes);
          return json({ scan });
        }
        if (req.method === "GET") return json({ scan: await getScan(scanId, user.id) });
      }

      // --- marketplace
      if (path === "/api/marketplace" && req.method === "GET") {
        const listings = await marketplace();
        return json({ vehicles: await Promise.all(listings.map(listingSummary)) });
      }

      const recent = /^\/api\/vehicles\/([A-Za-z0-9]+)$/.exec(path);
      if (recent && req.method === "GET") {
        await requireUser(req);
        const decode = await decodeVin(recent[1].toUpperCase());
        return json({ report: await buildReport(decode) });
      }

      // --- saved
      if (path === "/api/saved" && req.method === "GET") {
        const user = await requireUser(req);
        return json({ vehicles: await savedList(user) });
      }

      if (path === "/api/saved" && req.method === "POST") {
        const user = await requireUser(req);
        const data = await body(req);
        const vin = inspectVin(String(data.vin ?? "")).vin;
        if (vin.length !== 17) throw new HttpError(400, "Enter a 17-digit VIN.");
        await db
          .query(
            "INSERT INTO saved (user_id, vin, created_at) VALUES (?1, ?2, ?3) ON CONFLICT DO NOTHING",
          )
          .run(user.id, vin, now());
        return json({ vehicles: await savedList(user) }, 201);
      }

      const savedDelete = /^\/api\/saved\/([A-Za-z0-9]+)$/.exec(path);
      if (savedDelete && req.method === "DELETE") {
        const user = await requireUser(req);
        await db
          .query("DELETE FROM saved WHERE user_id = ?1 AND vin = ?2")
          .run(user.id, savedDelete[1].toUpperCase());
        return json({ vehicles: await savedList(user) });
      }

      return json({ error: "Not found." }, 404);
    } catch (error) {
      if (error instanceof HttpError) return json({ error: error.message }, error.status);
      console.error("[proflane]", error);
      return json({ error: "Server error." }, 500);
    }
  },
});

console.log(`Proflane API on http://localhost:${server.port}`);
console.log(`Database: Supabase Postgres (${process.env.PGHOST ?? "default pooler"})`);
console.log(`Vision provider: ${process.env.VISION_API_KEY ? "configured" : "demo mode (set VISION_API_KEY to read real photos)"}`);
