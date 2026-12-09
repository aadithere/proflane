import { db, now } from "./db";

const VIN_CHARS = "0123456789ABCDEFGHJKLMNPRSTUVWXYZ";
const WEIGHTS = [8, 7, 6, 5, 4, 3, 2, 10, 0, 9, 8, 7, 6, 5, 4, 3, 2];
const TRANSLIT: Record<string, number> = {
  A: 1, B: 2, C: 3, D: 4, E: 5, F: 6, G: 7, H: 8,
  J: 1, K: 2, L: 3, M: 4, N: 5, P: 7, R: 9,
  S: 2, T: 3, U: 4, V: 5, W: 6, X: 7, Y: 8, Z: 9,
};

export function normalizeVin(raw: string): string {
  return raw.toUpperCase().replace(/[^A-Z0-9]/g, "");
}

/** ISO 3779 check digit (position 9). North American VINs carry it; others may not. */
export function vinCheckDigit(vin: string): string {
  let sum = 0;
  for (let i = 0; i < 17; i++) {
    const ch = vin[i];
    const value = /\d/.test(ch) ? Number(ch) : TRANSLIT[ch];
    if (value === undefined) return "";
    sum += value * WEIGHTS[i];
  }
  const remainder = sum % 11;
  return remainder === 10 ? "X" : String(remainder);
}

export type VinCheck = {
  vin: string;
  wellFormed: boolean;
  checkDigit: string;
  checkDigitValid: boolean;
};

export function inspectVin(raw: string): VinCheck {
  const vin = normalizeVin(raw);
  const wellFormed = vin.length === 17 && [...vin].every((c) => VIN_CHARS.includes(c));
  const checkDigit = wellFormed ? vinCheckDigit(vin) : "";
  return {
    vin,
    wellFormed,
    checkDigit,
    checkDigitValid: wellFormed && checkDigit !== "" && vin[8] === checkDigit,
  };
}

export type Decode = {
  vin: string;
  make: string;
  model: string;
  year: number;
  series: string;
  trim: string;
  bodyClass: string;
  engine: string;
  fuel: string;
  drive: string;
  transmission: string;
  doors: string;
  plant: string;
  plantCountry: string;
  vehicleType: string;
  source: "nhtsa" | "offline";
  warnings: string[];
};

function clean(value: unknown): string {
  if (typeof value !== "string") return "";
  const text = value.trim();
  return text === "Not Applicable" || text === "0" ? "" : text;
}

function pick(row: Record<string, unknown>, ...keys: string[]): string {
  for (const key of keys) {
    const value = clean(row[key]);
    if (value) return value;
  }
  return "";
}

const NHTSA = "https://vpic.nhtsa.dot.gov/api/vehicles/DecodeVinValuesExtended";

/** Decode a VIN through NHTSA vPIC. Results are cached in SQLite. */
export async function decodeVin(vin: string): Promise<Decode> {
  const cached = (await db.query("SELECT payload FROM reports WHERE vin = ?1").get(vin)) as
    | { payload: string }
    | null;
  if (cached) {
    try {
      const parsed = JSON.parse(cached.payload) as { decode?: Decode };
      if (parsed.decode) return parsed.decode;
    } catch {
      // fall through to a fresh decode
    }
  }

  let data: Decode;
  try {
    const response = await fetch(`${NHTSA}/${encodeURIComponent(vin)}?format=json`, {
      signal: AbortSignal.timeout(9000),
    });
    if (!response.ok) throw new Error(`NHTSA ${response.status}`);
    const body = (await response.json()) as { Results?: Record<string, unknown>[] };
    const row = body.Results?.[0] ?? {};
    const warnings: string[] = [];
    const errorText = clean(row.ErrorText);
    if (errorText) warnings.push(errorText);

    const cylinders = pick(row, "EngineCylinders");
    const displacement = pick(row, "DisplacementL");
    const engineParts = [
      displacement ? `${Number(displacement).toFixed(1)}L` : "",
      cylinders ? `${cylinders}-cyl` : "",
    ].filter(Boolean);

    data = {
      vin,
      make: pick(row, "Make").toUpperCase(),
      model: pick(row, "Model"),
      year: Number(pick(row, "ModelYear")) || 0,
      series: pick(row, "Series", "Series2"),
      trim: pick(row, "Trim"),
      bodyClass: pick(row, "BodyClass"),
      engine: engineParts.join(" "),
      fuel: pick(row, "FuelTypePrimary"),
      drive: pick(row, "DriveType"),
      transmission: pick(row, "TransmissionStyle"),
      doors: pick(row, "Doors"),
      plant: pick(row, "PlantCity"),
      plantCountry: pick(row, "PlantCountry"),
      vehicleType: pick(row, "VehicleType"),
      source: "nhtsa",
      warnings,
    };
  } catch (error) {
    data = {
      vin,
      make: "",
      model: "",
      year: 0,
      series: "",
      trim: "",
      bodyClass: "",
      engine: "",
      fuel: "",
      drive: "",
      transmission: "",
      doors: "",
      plant: "",
      plantCountry: "",
      vehicleType: "",
      source: "offline",
      warnings: [
        `NHTSA lookup failed: ${error instanceof Error ? error.message : "unknown error"}`,
      ],
    };
  }

  await cacheDecode(data);
  return data;
}

export async function cacheDecode(decode: Decode): Promise<void> {
  const existing = (await db.query("SELECT payload FROM reports WHERE vin = ?1").get(decode.vin)) as
    | { payload: string }
    | null;
  let merged: Record<string, unknown> = {};
  if (existing) {
    try {
      merged = JSON.parse(existing.payload);
    } catch {
      merged = {};
    }
  }
  merged.decode = decode;
  await db
    .query(
      `INSERT INTO reports (vin, payload, created_at) VALUES (?1, ?2, ?3)
       ON CONFLICT(vin) DO UPDATE SET payload = excluded.payload`,
    )
    .run(decode.vin, JSON.stringify(merged), now());
}

/* --------------------------------- recalls -------------------------------- */

export type Recall = {
  campaign: string;
  component: string;
  summary: string;
  remedy: string;
  reportDate: string;
};

export type RecallResult = {
  source: "nhtsa" | "offline";
  count: number;
  items: Recall[];
  note: string;
};

/**
 * Real open recalls from NHTSA (no key needed). Recall data is per make, model
 * and year, not per VIN, so the answer is shared by every car of that year.
 */
export async function fetchRecalls(decode: Decode): Promise<RecallResult> {
  const cached = (await cachedPayload(decode.vin))?.recalls as RecallResult | undefined;
  if (cached && cached.source === "nhtsa") return cached;

  if (!decode.make || !decode.model || !decode.year) {
    return { source: "offline", count: 0, items: [], note: "Make, model or year is unknown, so recalls cannot be listed." };
  }

  const query = new URLSearchParams({
    make: decode.make,
    model: decode.model,
    modelYear: String(decode.year),
  });
  try {
    const response = await fetch(`https://api.nhtsa.gov/recalls/recallsByVehicle?${query}`, {
      signal: AbortSignal.timeout(9000),
      headers: { accept: "application/json" },
    });
    // NHTSA answers 400 for a valid request that has no matches, so read the body anyway.
    const body = (await response.json().catch(() => null)) as {
      results?: Record<string, unknown>[];
      Count?: number;
    } | null;
    if (!body) throw new Error(`NHTSA recalls ${response.status}`);
    const items: Recall[] = (body.results ?? []).slice(0, 25).map((row) => ({
      campaign: clean(row.NHTSACampaignNumber),
      component: clean(row.Component),
      summary: clean(row.Summary).slice(0, 400),
      remedy: clean(row.Remedy).slice(0, 300),
      reportDate: clean(row.ReportReceivedDate),
    }));
    const result: RecallResult = {
      source: "nhtsa",
      count: items.length,
      items,
      note: items.length === 0 ? "No open recall for this year and model." : `${items.length} recall campaign(s) on record.`,
    };
    await savePayloadSection(decode.vin, "recalls", result);
    return result;
  } catch (error) {
    return {
      source: "offline",
      count: 0,
      items: [],
      note: `NHTSA recall lookup failed: ${error instanceof Error ? error.message : "unknown error"}`,
    };
  }
}

export async function savePayloadSection(vin: string, key: string, value: unknown): Promise<void> {
  const payload = (await cachedPayload(vin)) ?? {};
  payload[key] = value;
  await db
    .query(
      `INSERT INTO reports (vin, payload, created_at) VALUES (?1, ?2, ?3)
       ON CONFLICT(vin) DO UPDATE SET payload = excluded.payload`,
    )
    .run(vin, JSON.stringify(payload), now());
}

export async function cachedPayload(vin: string): Promise<Record<string, unknown> | null> {
  const row = (await db.query("SELECT payload FROM reports WHERE vin = ?1").get(vin)) as
    | { payload: string }
    | null;
  if (!row) return null;
  try {
    return JSON.parse(row.payload) as Record<string, unknown>;
  } catch {
    return null;
  }
}
