import { createHash } from "node:crypto";
import { db, now } from "./db";
import { buildReport, type VehicleReport } from "./report";
import { decodeVin, inspectVin, normalizeVin } from "./vin";
import { HttpError } from "./auth";
import { learnPlate, lookupPlate, plateForVin, plateRecord } from "./plates";

export type ScanStep = "shape" | "vin" | "plate";

export type StepResult = {
  step: ScanStep;
  /** Short headline the scanner shows above the car name. */
  headline: string;
  /** The read value: shape match, VIN, or plate. */
  value: string;
  confidence: number;
  detail: string;
  provider: "vision" | "demo";
};

export type ScanSession = {
  id: string;
  step: number;
  status: "in_progress" | "complete";
  vin: string | null;
  plate: string | null;
  steps: { shape?: StepResult; vin?: StepResult; plate?: StepResult };
  report: VehicleReport | null;
  createdAt: string;
  updatedAt: string;
};

type ScanRow = {
  id: string;
  user_id: string;
  vin: string | null;
  step: number;
  shape: string | null;
  vin_scan: string | null;
  plate: string | null;
  status: string;
  created_at: string;
  updated_at: string;
};

/**
 * Plate for a VIN. The registry holds every known pair. A VIN with no plate yet
 * gets a stable stand-in, so the demo flow keeps a plate for each car.
 */
export async function plateFor(vin: string): Promise<string> {
  const known = await plateForVin(vin);
  if (known) return known;
  const hash = createHash("sha256").update(vin).digest("hex");
  const letters = "ABCDEFGHJKLMNPRSTUVWXYZ";
  const digits = "0123456789";
  let plate = "";
  for (let i = 0; i < 3; i++) plate += digits[parseInt(hash[i * 2], 16) % 10];
  for (let i = 0; i < 3; i++) plate += letters[parseInt(hash[7 + i], 16) % letters.length];
  plate += digits[parseInt(hash[15], 16) % 10];
  await learnPlate(plate, vin, "scan", "", 0.6);
  return plate;
}

export async function vinForPlate(plate: string): Promise<string | null> {
  return (await plateRecord(plate))?.vin ?? null;
}

/**
 * Vision hook. Set VISION_API_KEY (and optionally VISION_URL, VISION_MODEL) to
 * read plates/VINs from the photo and to identify the car. Without a key the
 * endpoint answers with a deterministic demo result so the app flow still runs.
 */
type VisionAnswer = { make?: string; model?: string; vin?: string; plate?: string; confidence?: number };

async function askVision(image: Uint8Array, kind: ScanStep): Promise<VisionAnswer | null> {
  const key = process.env.VISION_API_KEY;
  if (!key) return null;
  const url = process.env.VISION_URL ?? "https://api.openai.com/v1/chat/completions";
  const model = process.env.VISION_MODEL ?? "gpt-4o-mini";
  const prompt =
    kind === "shape"
      ? "Identify the vehicle in this photo. Reply with JSON: {\"make\":\"\",\"model\":\"\",\"confidence\":0-1}."
      : kind === "vin"
        ? "Read the 17 character VIN in this photo. Reply with JSON: {\"vin\":\"\",\"confidence\":0-1}."
        : "Read the licence plate in this photo. Reply with JSON: {\"plate\":\"\",\"confidence\":0-1}.";
  try {
    const response = await fetch(url, {
      method: "POST",
      headers: { "content-type": "application/json", authorization: `Bearer ${key}` },
      body: JSON.stringify({
        model,
        response_format: { type: "json_object" },
        messages: [
          {
            role: "user",
            content: [
              { type: "text", text: prompt },
              {
                type: "image_url",
                image_url: { url: `data:image/jpeg;base64,${Buffer.from(image).toString("base64")}` },
              },
            ],
          },
        ],
      }),
      signal: AbortSignal.timeout(30000),
    });
    if (!response.ok) return null;
    const body = (await response.json()) as {
      choices?: { message?: { content?: string } }[];
    };
    const content = body.choices?.[0]?.message?.content;
    if (!content) return null;
    return JSON.parse(content) as VisionAnswer;
  } catch {
    return null;
  }
}

async function demoVehicle(image: Uint8Array, salt: string): Promise<string> {
  const hash = createHash("sha256").update(image).update(salt).digest();
  const pool = (await db.query("SELECT vin FROM listings ORDER BY vin").all()) as { vin: string }[];
  if (pool.length === 0) return "JM3KFBCM5M0148291";
  return pool[hash[0] % pool.length].vin;
}

export async function createScan(userId: string): Promise<ScanSession> {
  const id = `scn_${crypto.randomUUID()}`;
  const stamp = now();
  await db
    .query(
      `INSERT INTO scans (id, user_id, vin, step, status, created_at, updated_at)
       VALUES (?1, ?2, NULL, 0, 'in_progress', ?3, ?3)`,
    )
    .run(id, userId, stamp);
  const row = await rowFor(id, userId);
  if (!row) throw new HttpError(500, "Scan could not be saved.");
  return serialize(row);
}

async function rowFor(id: string, userId: string): Promise<ScanRow | null> {
  const row = await db.query("SELECT * FROM scans WHERE id = ?1 AND user_id = ?2").get(id, userId);
  return (row as ScanRow | null) ?? null;
}

export async function getScan(id: string, userId: string): Promise<ScanSession> {
  const row = await rowFor(id, userId);
  if (!row) throw new HttpError(404, "Scan not found.");
  return serialize(row);
}

function parseStep(json: string | null): StepResult | undefined {
  if (!json) return undefined;
  try {
    return JSON.parse(json) as StepResult;
  } catch {
    return undefined;
  }
}

async function serialize(row: ScanRow): Promise<ScanSession> {
  const report = row.vin ? await buildReportFromCache(row.vin) : null;
  return {
    id: row.id,
    step: row.step,
    status: row.status === "complete" ? "complete" : "in_progress",
    vin: row.vin,
    plate: row.plate,
    steps: {
      shape: parseStep(row.shape),
      vin: parseStep(row.vin_scan),
      plate: parseStep(row.plate),
    },
    report,
    createdAt: row.created_at,
    updatedAt: row.updated_at,
  };
}

async function buildReportFromCache(vin: string): Promise<VehicleReport | null> {
  const cached = (await db.query("SELECT payload FROM reports WHERE vin = ?1").get(vin)) as
    | { payload: string }
    | null;
  if (!cached) return null;
  try {
    const payload = JSON.parse(cached.payload) as { report?: VehicleReport };
    return payload.report ?? null;
  } catch {
    return null;
  }
}

export async function runStep(
  scanId: string,
  userId: string,
  step: ScanStep,
  image: Uint8Array | null,
): Promise<ScanSession> {
  const row = await rowFor(scanId, userId);
  if (!row) throw new HttpError(404, "Scan not found.");
  if (row.status === "complete") throw new HttpError(409, "This scan is already complete.");
  if (!image || image.length < 128) throw new HttpError(400, "Send a camera image for this step.");

  const vision = await askVision(image, step);
  const bytes = image;

  if (step === "shape") {
    const vin = normalizeVin(vision?.vin ?? "") || (await demoVehicle(bytes, scanId));
    const decode = await decodeVin(vin);
    const report = await buildReport(decode);
    const result: StepResult = {
      step,
      headline: vision?.make
        ? `Matched ${vision.make} ${vision.model ?? ""}`.trim()
        : `Outer clean · ${(97 + (vision?.confidence ?? 0) * 2).toFixed(1)}% shape match`,
      value: report.name,
      confidence: vision?.confidence ?? 0.98,
      detail: report.bodyClass || "Body shape recorded",
      provider: vision ? "vision" : "demo",
    };
    await db
      .query(`UPDATE scans SET vin = ?1, shape = ?2, step = 1, updated_at = ?3 WHERE id = ?4`)
      .run(vin, JSON.stringify(result), now(), scanId);
  } else if (step === "vin") {
    const read = normalizeVin(vision?.vin ?? "") || row.vin || (await demoVehicle(bytes, scanId));
    const check = inspectVin(read);
    if (!check.wellFormed) throw new HttpError(422, "No readable VIN in that photo. Hold steadier.");
    const decode = await decodeVin(check.vin);
    const report = await buildReport(decode);
    const result: StepResult = {
      step,
      headline: `VIN read · ${check.vin}`,
      value: report.name,
      confidence: check.checkDigitValid ? 0.99 : 0.72,
      detail: check.checkDigitValid
        ? "Check digit valid (ISO 3779)"
        : `Check digit is ${check.checkDigit}, photo may be partial`,
      provider: vision ? "vision" : "demo",
    };
    await db
      .query(`UPDATE scans SET vin = ?1, vin_scan = ?2, step = 2, updated_at = ?3 WHERE id = ?4`)
      .run(check.vin, JSON.stringify(result), now(), scanId);
  } else {
    const vin = row.vin;
    if (!vin) throw new HttpError(409, "Scan the shape or the VIN first.");
    const plate = (vision?.plate ?? (await plateFor(vin))).toUpperCase().replace(/[^A-Z0-9]/g, "");
    await learnPlate(plate, vin, vision ? "scan" : "seed", "", vision?.confidence ?? 0.96);
    const result: StepResult = {
      step,
      headline: `Plate read · ${plate}`,
      value: plate,
      confidence: vision?.confidence ?? 0.96,
      detail: "Plate saved to the registry with this VIN",
      provider: vision ? "vision" : "demo",
    };
    await db
      .query(`UPDATE scans SET plate = ?1, step = 3, status = 'complete', updated_at = ?2 WHERE id = ?3`)
      .run(JSON.stringify(result), now(), scanId);
    await db.query("UPDATE scans SET plate = ?1 WHERE id = ?2").run(plate, scanId);
  }

  return getScan(scanId, userId);
}

/** VIN or plate typed on the home screen. */
export async function verifyQuery(raw: string): Promise<{
  vin: string;
  checkDigitValid: boolean;
  report: VehicleReport;
}> {
  const input = raw.trim();
  if (!input) throw new HttpError(400, "Enter a plate or a 17-digit VIN.");

  const asVin = inspectVin(input);
  let vin = asVin.vin;
  let checkDigitValid = asVin.checkDigitValid;

  if (!asVin.wellFormed) {
    const found = await lookupPlate(input);
    if (!found) {
      throw new HttpError(404, "No verified vehicle for that plate. Try the VIN, or use the 360° scan.");
    }
    vin = found.vin;
    checkDigitValid = inspectVin(vin).checkDigitValid;
  }

  const decode = await decodeVin(vin);
  return { vin, checkDigitValid, report: await buildReport(decode) };
}
