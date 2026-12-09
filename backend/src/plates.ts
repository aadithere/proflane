import { db, now } from "./db";
import { HttpError } from "./auth";
import { normalizeVin } from "./vin";

/**
 * Plate registry.
 *
 * A plate is not a public fact. Some US states sell a plate-to-VIN lookup, and
 * vendors resell it with an API key. So the lookup runs in three steps:
 *   1. the local registry (rows learned from a scan or added by the state data we hold)
 *   2. a vendor API when PLATE_LOOKUP_URL is set
 *   3. a clear 404 that tells the user to scan the VIN instead
 * Every vendor hit is written back to the registry, so the second lookup is local.
 */

export type PlateRecord = {
  plate: string;
  region: string;
  vin: string;
  source: "seed" | "scan" | "manual" | "provider";
  confidence: number;
  verified_at: string;
  lookups: number;
};

type PlateRow = {
  plate: string;
  region: string;
  vin: string;
  source: string;
  confidence: number;
  verified_at: string;
  lookups: number;
};

export function normalizePlate(raw: string): string {
  return raw.toUpperCase().replace(/[^A-Z0-9]/g, "");
}

async function rowFor(plate: string): Promise<PlateRow | null> {
  const row = await db.query("SELECT * FROM plates WHERE plate = ?1").get(normalizePlate(plate));
  return (row as PlateRow | null) ?? null;
}

export async function plateRecord(plate: string): Promise<PlateRecord | null> {
  const row = await rowFor(plate);
  if (!row) return null;
  return { ...row, source: row.source as PlateRecord["source"] };
}

export async function plateForVin(vin: string): Promise<string | null> {
  const row = (await db
    .query("SELECT plate FROM plates WHERE vin = ?1 ORDER BY confidence DESC, verified_at DESC")
    .get(vin.toUpperCase())) as { plate: string } | null;
  return row?.plate ?? null;
}

/** Add or refresh a plate → VIN pair. A new pair with a higher source wins. */
export async function learnPlate(
  plate: string,
  vin: string,
  source: PlateRecord["source"],
  region = "",
  confidence = source === "provider" ? 0.95 : source === "scan" ? 0.9 : 0.99,
): Promise<void> {
  const cleanPlate = normalizePlate(plate);
  const cleanVin = normalizeVin(vin);
  if (cleanPlate.length < 2 || cleanVin.length !== 17) return;

  const rank: Record<PlateRecord["source"], number> = {
    manual: 4,
    seed: 3,
    provider: 2,
    scan: 1,
  };
  const existing = await rowFor(cleanPlate);
  if (existing) {
    // Keep the stronger record. A scan read can be wrong; a state record is not.
    if (existing.vin !== cleanVin && rank[source] <= rank[existing.source as PlateRecord["source"]]) return;
    // A weaker source must not lower the confidence of a known pair.
    if (existing.vin === cleanVin && rank[source] < rank[existing.source as PlateRecord["source"]]) return;
  }

  await db
    .query(
      `INSERT INTO plates (plate, region, vin, source, confidence, verified_at, lookups)
       VALUES (?1, ?2, ?3, ?4, ?5, ?6, 0)
       ON CONFLICT (plate) DO UPDATE SET
         vin = excluded.vin,
         region = CASE WHEN excluded.region <> '' THEN excluded.region ELSE plates.region END,
         source = excluded.source,
         confidence = excluded.confidence,
         verified_at = excluded.verified_at`,
    )
    .run(cleanPlate, region.toUpperCase().slice(0, 3), cleanVin, source, confidence, now());
}

export async function countLookup(plate: string): Promise<void> {
  await db
    .query("UPDATE plates SET lookups = lookups + 1 WHERE plate = ?1")
    .run(normalizePlate(plate));
}

/* ------------------------------- vendor API ------------------------------- */

export type PlateLookup = {
  plate: string;
  region: string;
  vin: string;
  source: PlateRecord["source"];
  confidence: number;
  provider: string | null;
};

type VendorAnswer = { vin?: string; Vin?: string; plate?: string; state?: string; confidence?: number };

function pickVin(value: unknown): string | null {
  if (!value || typeof value !== "object") return null;
  const record = value as Record<string, unknown>;
  for (const key of ["vin", "Vin", "VIN", "vehicle_vin", "vehicleVin"]) {
    const raw = record[key];
    if (typeof raw === "string" && normalizeVin(raw).length === 17) return normalizeVin(raw);
  }
  for (const key of ["data", "result", "results", "vehicle"]) {
    const nested = record[key];
    if (Array.isArray(nested) && nested.length > 0) {
      const first = pickVin(nested[0]);
      if (first) return first;
    }
    if (nested && typeof nested === "object") {
      const found = pickVin(nested);
      if (found) return found;
    }
  }
  return null;
}

/**
 * Ask the vendor for the VIN. PLATE_LOOKUP_URL holds a {plate} placeholder,
 * for example https://api.example.com/v1/plates/{plate}?state={region}.
 */
async function askVendor(plate: string, region: string): Promise<VendorAnswer | null> {
  const template = process.env.PLATE_LOOKUP_URL;
  if (!template) return null;
  const url = template
    .replace("{plate}", encodeURIComponent(plate))
    .replace("{region}", encodeURIComponent(region || process.env.PLATE_DEFAULT_REGION || ""));
  const headers: Record<string, string> = { accept: "application/json" };
  const key = process.env.PLATE_API_KEY;
  if (key) {
    if ((process.env.PLATE_AUTH_STYLE ?? "bearer").toLowerCase() === "query") {
      headers["x-api-key"] = key;
    } else {
      headers.authorization = `Bearer ${key}`;
    }
  }
  try {
    const response = await fetch(url, { headers, signal: AbortSignal.timeout(12000) });
    if (!response.ok) return null;
    const body = (await response.json()) as Record<string, unknown>;
    const vin = pickVin(body);
    if (!vin) return null;
    return { vin, plate, state: String(body.state ?? ""), confidence: 0.95 };
  } catch {
    return null;
  }
}

export async function lookupPlate(rawPlate: string, region = ""): Promise<PlateLookup | null> {
  const plate = normalizePlate(rawPlate);
  if (plate.length < 2) return null;

  const local = await plateRecord(plate);
  if (local) {
    await countLookup(plate);
    return {
      plate: local.plate,
      region: local.region,
      vin: local.vin,
      source: local.source,
      confidence: local.confidence,
      provider: null,
    };
  }

  const vendor = await askVendor(plate, region);
  if (vendor?.vin) {
    await learnPlate(plate, vendor.vin, "provider", vendor.state ?? region, vendor.confidence ?? 0.95);
    await countLookup(plate);
    return {
      plate,
      region: (vendor.state ?? region).toUpperCase().slice(0, 3),
      vin: vendor.vin,
      source: "provider",
      confidence: vendor.confidence ?? 0.95,
      provider: "vendor",
    };
  }

  return null;
}

/** Registry size, for the health check. */
export async function plateCount(): Promise<number> {
  const row = (await db.query("SELECT COUNT(*) AS n FROM plates").get()) as { n: number | string } | null;
  return Number(row?.n ?? 0);
}

export async function allPlates(limit = 50): Promise<PlateRecord[]> {
  const rows = (await db
    .query("SELECT * FROM plates ORDER BY verified_at DESC LIMIT ?1")
    .all(limit)) as PlateRow[];
  return rows.map((row) => ({ ...row, source: row.source as PlateRecord["source"] }));
}

export async function requirePlate(rawPlate: string, region = ""): Promise<PlateLookup> {
  const result = await lookupPlate(rawPlate, region);
  if (!result) {
    const key = normalizePlate(rawPlate);
    throw new HttpError(
      404,
      key.length < 2 || key.length > 8
        ? "That does not look like a plate. Use 2 to 8 letters and digits, or scan the VIN."
        : process.env.PLATE_LOOKUP_URL
          ? `Plate ${key} is not in the registry and the plate provider has no record.`
          : `Plate ${key} is not in the registry. Set PLATE_LOOKUP_URL and PLATE_API_KEY to add a plate provider, or scan the VIN.`,
    );
  }
  return result;
}

/* --------------------------------- seeding -------------------------------- */

/** Demo plates for the seeded inventory. A real deployment replaces these with state data. */
const SEED: { plate: string; vin: string; region: string }[] = [
  { plate: "7TRK924", vin: "JM3KFBCM5M0148291", region: "CA" },
  { plate: "8XLC318", vin: "2T3P1RFV8KW034812", region: "WA" },
  { plate: "5KDM771", vin: "2HGFC2F69LH519034", region: "OR" },
];

export async function seedPlates(): Promise<void> {
  for (const item of SEED) await learnPlate(item.plate, item.vin, "seed", item.region, 0.99);
}
