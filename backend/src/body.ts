import { createHash } from "node:crypto";
import { db, now } from "./db";
import { HttpError } from "./auth";
import { measureImage, type ImageStats } from "./image";

/* ---------------------------------------------------------------------------
 * Capture guide: what the app shows before the user starts the body scan.
 * ------------------------------------------------------------------------ */

export type GuideShot = {
  panel: string;
  hint: string;
  distance: string;
  angle: string;
};

export type BodyGuide = {
  version: number;
  shots: GuideShot[];
  lighting: string[];
  avoid: string[];
  paint: string[];
  minLighting: number;
};

export const BODY_GUIDE: BodyGuide = {
  version: 1,
  shots: [
    {
      panel: "Front",
      hint: "Bumper, grille and both headlights. Stand square to the car.",
      distance: "1.5–2 m",
      angle: "Straight on, camera at bumper height",
    },
    {
      panel: "Hood",
      hint: "Leading edge, both fenders and the hood line.",
      distance: "1.2–1.5 m",
      angle: "45° from the front corner",
    },
    {
      panel: "Left",
      hint: "Both doors and the rear quarter. Step back for a flat view.",
      distance: "2 m",
      angle: "90° to the doors, low sun behind you",
    },
    {
      panel: "Right",
      hint: "Mirror, both doors and the wheel arches.",
      distance: "2 m",
      angle: "90° to the doors, low sun behind you",
    },
    {
      panel: "Rear",
      hint: "Bumper, tailgate and both tail lights.",
      distance: "1.5–2 m",
      angle: "Straight on, camera at bumper height",
    },
    {
      panel: "Roof",
      hint: "Roof panel and pillars. Look for hail dents and water spots.",
      distance: "2–2.5 m",
      angle: "From the side, grazing light",
    },
  ],
  lighting: [
    "Shoot in soft daylight or open shade. Cloudy light shows dents best.",
    "Keep the light low and across the panel (grazing light). It makes dents and waves visible.",
    "Hold the phone still and fill the frame with one panel. No crop, no zoom.",
    "Turn the flash off unless the panel is in deep shade. Use a second phone light at 45° for dark paint.",
    "Do not shoot toward the sun, and keep the sun off the lens. Glare hides scratches.",
    "Take each panel twice: one straight on, one at 45°.",
  ],
  avoid: [
    "Direct noon sun on a horizontal panel",
    "Wet paint (water beads look like chips)",
    "Night shots with only the phone flash",
    "Heavy shadow from trees or buildings across the panel",
  ],
  paint: [
    "Original paint reads even. A repair shows a different orange-peel texture or a colour step at the panel edge.",
    "Check panel gaps and the edge of the door, hood and trunk for overspray lines.",
    "A blend panel (half repainted) often shows a soft colour change down the middle.",
  ],
  minLighting: 55,
};

/* ---------------------------------------------------------------------------
 * Types
 * ------------------------------------------------------------------------ */

export type DefectBox = { x: number; y: number; w: number; h: number };
export type Severity = "minor" | "moderate" | "major";
export type PaintVerdict = "original" | "repainted" | "overspray" | "blend";

export type Defect = {
  id: string;
  panel: string;
  type: string;
  severity: Severity;
  confidence: number;
  note: string;
  box: DefectBox;
  /** Paint findings are the marks that point to a repair, not to damage. */
  paintMark: boolean;
};

export type PaintFinding = {
  panel: string;
  verdict: PaintVerdict;
  confidence: number;
  note: string;
};

export type LightingReport = {
  score: number;
  level: "good" | "fair" | "poor";
  issues: string[];
  advice: string[];
};

export type BodyInspection = {
  id: string;
  vin: string;
  panel: string;
  score: number;
  provider: "vision" | "demo";
  defects: Defect[];
  paint: { matchPercent: number; findings: PaintFinding[] };
  lighting: LightingReport;
  summary: string;
  /** True when the light was too weak to trust the result. */
  retake: boolean;
  /** Measured light of the uploaded photo. Null when the photo could not be read. */
  metrics: ImageStats | null;
  createdAt: string;
  /** The demo generator invents the boxes. Only a vision provider gives real ones. */
  synthetic: boolean;
  guideVersion: number;
};

/* ---------------------------------------------------------------------------
 * Vision provider (OpenAI-compatible, same env vars as the plate/VIN reader)
 * ------------------------------------------------------------------------ */

type RawBox = { x?: number; y?: number; w?: number; h?: number };
type RawDefect = {
  type?: string;
  panel?: string;
  severity?: string;
  confidence?: number;
  note?: string;
  box?: RawBox;
  paintMark?: boolean;
};
type RawAnswer = {
  lighting?: { score?: number; level?: string; issues?: string[]; advice?: string[] };
  defects?: RawDefect[];
  paint?: { matchPercent?: number; findings?: { panel?: string; verdict?: string; confidence?: number; note?: string }[] };
  summary?: string;
};

const DEFECT_TYPES = [
  "Scratch",
  "Dent",
  "Paint chip",
  "Crack",
  "Rust",
  "Scuff",
  "Panel gap",
  "Overspray",
  "Repaint",
  "Hail dent",
];

function clamp01(value: number): number {
  return Math.max(0, Math.min(1, value));
}

function clampBox(box: RawBox | undefined): DefectBox {
  const x = clamp01(Number(box?.x ?? 0.3));
  const y = clamp01(Number(box?.y ?? 0.3));
  const w = Math.max(0.02, Math.min(1 - x, Number(box?.w ?? 0.2) || 0.2));
  const h = Math.max(0.02, Math.min(1 - y, Number(box?.h ?? 0.2) || 0.2));
  return { x: Number(x.toFixed(4)), y: Number(y.toFixed(4)), w: Number(w.toFixed(4)), h: Number(h.toFixed(4)) };
}

function severityOf(raw: string | undefined): Severity {
  const text = (raw ?? "").toLowerCase();
  if (text.includes("major") || text.includes("severe") || text.includes("heavy")) return "major";
  if (text.includes("moderate") || text.includes("medium")) return "moderate";
  return "minor";
}

async function askBodyVision(image: Uint8Array, panel: string): Promise<RawAnswer | null> {
  const key = process.env.VISION_API_KEY;
  if (!key) return null;
  const url = process.env.VISION_URL ?? "https://api.openai.com/v1/chat/completions";
  const model = process.env.VISION_MODEL ?? "gpt-4o-mini";
  const prompt = [
    `You inspect used car body panels. The photo shows the ${panel} of one car.`,
    "Find body damage and paint repair marks. Reply with JSON only:",
    '{"lighting":{"score":0-100,"level":"good|fair|poor","issues":["..."],"advice":["..."]},',
    '"defects":[{"type":"Scratch|Dent|Paint chip|Crack|Rust|Scuff|Panel gap|Hail dent","severity":"minor|moderate|major","confidence":0-1,"note":"short reason","box":{"x":0-1,"y":0-1,"w":0-1,"h":0-1}}],',
    '"paint":{"matchPercent":0-100,"findings":[{"panel":"' + panel + '","verdict":"original|repainted|overspray|blend","confidence":0-1,"note":"..."}]},',
    '"summary":"one sentence"}',
    "Box origin is the top-left of the photo. Make each box tight around the damage.",
    "Report paint marks (overspray, repaint, colour mismatch, blend) as defects with type Overspray or Repaint and paintMark true.",
    "If the photo is too dark, too bright or blurred, say so in lighting.issues and keep defects empty.",
    "Do not invent damage. An undamaged panel gets an empty defects list.",
  ].join(" ");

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
      signal: AbortSignal.timeout(45000),
    });
    if (!response.ok) return null;
    const body = (await response.json()) as { choices?: { message?: { content?: string } }[] };
    const content = body.choices?.[0]?.message?.content;
    if (!content) return null;
    return JSON.parse(content) as RawAnswer;
  } catch {
    return null;
  }
}

/* ---------------------------------------------------------------------------
 * Demo generator: deterministic per photo, so the flow works without a key.
 * ------------------------------------------------------------------------ */

type DemoDefect = { type: string; note: string; box: DefectBox; severity: Severity; paintMark?: boolean };

const DEMO: Record<string, DemoDefect[]> = {
  Front: [
    { type: "Scratch", note: "Two short scratches on the bumper cover, lower left", box: { x: 0.12, y: 0.58, w: 0.24, h: 0.08 }, severity: "minor" },
    { type: "Scuff", note: "Kerb scuff on the corner of the bumper", box: { x: 0.7, y: 0.62, w: 0.18, h: 0.12 }, severity: "moderate" },
    { type: "Paint chip", note: "Stone chips on the leading edge of the hood", box: { x: 0.34, y: 0.22, w: 0.16, h: 0.06 }, severity: "minor", paintMark: true },
  ],
  Hood: [
    { type: "Paint chip", note: "Stone chips along the front edge of the hood", box: { x: 0.28, y: 0.28, w: 0.2, h: 0.06 }, severity: "minor", paintMark: true },
    { type: "Dent", note: "Small dent in the hood, off-centre", box: { x: 0.52, y: 0.44, w: 0.12, h: 0.1 }, severity: "moderate" },
    { type: "Repaint", note: "Hood shows a different peel texture from the fenders", box: { x: 0.2, y: 0.42, w: 0.5, h: 0.3 }, severity: "minor", paintMark: true },
  ],
  Left: [
    { type: "Dent", note: "Door ding in the rear door, waist line", box: { x: 0.56, y: 0.48, w: 0.1, h: 0.08 }, severity: "minor" },
    { type: "Scratch", note: "Long scratch along the rear quarter", box: { x: 0.62, y: 0.55, w: 0.26, h: 0.05 }, severity: "major" },
    { type: "Overspray", note: "Dry overspray on the door edge and rubber trim", box: { x: 0.28, y: 0.4, w: 0.06, h: 0.34 }, severity: "moderate", paintMark: true },
  ],
  Right: [
    { type: "Scuff", note: "Mirror cap scuffed", box: { x: 0.18, y: 0.3, w: 0.09, h: 0.08 }, severity: "minor" },
    { type: "Rust", note: "Rust starting at the rear wheel arch", box: { x: 0.74, y: 0.62, w: 0.14, h: 0.12 }, severity: "major" },
    { type: "Blend", note: "Blend line visible across the front door", box: { x: 0.36, y: 0.34, w: 0.04, h: 0.4 }, severity: "moderate", paintMark: true },
  ],
  Rear: [
    { type: "Scratch", note: "Scratches on the rear bumper, right side", box: { x: 0.62, y: 0.52, w: 0.22, h: 0.08 }, severity: "moderate" },
    { type: "Paint chip", note: "Chipped paint at the tailgate edge", box: { x: 0.4, y: 0.36, w: 0.1, h: 0.05 }, severity: "minor", paintMark: true },
    { type: "Panel gap", note: "Tailgate gap is wider on the left", box: { x: 0.22, y: 0.3, w: 0.05, h: 0.32 }, severity: "minor" },
  ],
  Roof: [
    { type: "Hail dent", note: "Three small hail dents on the roof", box: { x: 0.4, y: 0.34, w: 0.16, h: 0.12 }, severity: "moderate" },
    { type: "Dent", note: "Dent near the roof rail", box: { x: 0.66, y: 0.42, w: 0.1, h: 0.08 }, severity: "minor" },
    { type: "Overspray", note: "Overspray mist on the C-pillar", box: { x: 0.16, y: 0.52, w: 0.12, h: 0.14 }, severity: "minor", paintMark: true },
  ],
};

const DEMO_LIGHTING: { score: number; issues: string[]; advice: string[] }[] = [
  {
    score: 88,
    issues: [],
    advice: ["Light is even. Result is reliable."],
  },
  {
    score: 71,
    issues: ["Soft shadow across the lower panel"],
    advice: ["Move one step to the side so the shadow falls off the panel."],
  },
  {
    score: 48,
    issues: ["Panel is underlit on the left half", "Low contrast hides fine scratches"],
    advice: [
      "Turn the car so the light comes across the panel, not from behind it.",
      "Use a second light at 45° or re-shoot in open shade, then scan again.",
    ],
  },
];

function seededRandom(image: Uint8Array, panel: string) {
  const digest = createHash("sha256").update(image).update(panel).digest();
  let index = 0;
  return () => {
    const value = digest[index % digest.length] / 255;
    index++;
    return value;
  };
}

function demoInspection(image: Uint8Array, panel: string, vin: string): {
  defects: Defect[];
  lighting: LightingReport;
  summary: string;
  synthetic: true;
} {
  const next = seededRandom(image, panel);
  const pool = DEMO[panel] ?? DEMO.Front;
  const count = 1 + Math.floor(next() * Math.min(3, pool.length));
  const chosen = pool.slice(0, count);

  const defects: Defect[] = chosen.map((item, index) => ({
    id: `d${index + 1}`,
    panel,
    type: item.type,
    severity: item.severity,
    confidence: Number((0.72 + next() * 0.24).toFixed(2)),
    note: item.note,
    box: clampBox({
      x: clamp01(item.box.x + (next() - 0.5) * 0.04),
      y: clamp01(item.box.y + (next() - 0.5) * 0.04),
      w: item.box.w,
      h: item.box.h,
    }),
    paintMark: item.paintMark === true,
  }));

  const lightPick = DEMO_LIGHTING[Math.floor(next() * 3) % DEMO_LIGHTING.length];
  const lighting: LightingReport = {
    score: lightPick.score,
    level: lightPick.score >= 80 ? "good" : lightPick.score >= 60 ? "fair" : "poor",
    issues: lightPick.issues,
    advice: lightPick.advice,
  };

  const major = defects.filter((d) => d.severity === "major").length;
  const summary =
    major > 0
      ? `${major} heavy mark${major > 1 ? "s" : ""} on the ${panel.toLowerCase()} panel. A body shop quote is advised.`
      : defects.length > 0
        ? `Light wear on the ${panel.toLowerCase()} panel, no structural sign.`
        : `No visible damage on the ${panel.toLowerCase()} panel.`;

  return { defects, lighting, summary, synthetic: true };
}

/* ---------------------------------------------------------------------------
 * Scoring and storage
 * ------------------------------------------------------------------------ */

/** Light quality measured from the pixels, not guessed. */
function measuredLighting(stats: ImageStats): LightingReport {
  const issues: string[] = [];
  const advice: string[] = [];
  let score = 100;

  if (stats.brightness < 70) {
    score -= 35;
    issues.push(`Panel is dark (brightness ${Math.round(stats.brightness)}/255)`);
    advice.push("Move into open shade, or add a light at 45° to the panel, and scan again.");
  } else if (stats.brightness < 100) {
    score -= 15;
    issues.push(`Light is low (brightness ${Math.round(stats.brightness)}/255)`);
    advice.push("Step towards the shade line or bring a second light.");
  }

  if (stats.brightness > 205) {
    score -= 25;
    issues.push(`Photo is bright (brightness ${Math.round(stats.brightness)}/255), paint may wash out`);
    advice.push("Step out of direct sun and shoot again in soft light.");
  }

  if (stats.glare > 0.08) {
    score -= 20;
    issues.push(`Glare covers ${Math.round(stats.glare * 100)}% of the frame`);
    advice.push("Change your angle so the sun does not reflect into the lens.");
  }

  if (stats.shadow > 0.25) {
    score -= 15;
    issues.push(`Deep shadow covers ${Math.round(stats.shadow * 100)}% of the frame`);
    advice.push("Walk to the side so the shadow falls off the panel.");
  }

  if (stats.contrast < 18) {
    score -= 20;
    issues.push("Low contrast: fine scratches and dents can hide");
    advice.push("Use grazing light across the panel, not light straight at it.");
  }

  const finalScore = Math.max(0, Math.min(100, score));
  if (issues.length === 0) advice.push("Light is even across the panel. Result is reliable.");

  return {
    score: finalScore,
    level: finalScore >= 80 ? "good" : finalScore >= 60 ? "fair" : "poor",
    issues,
    advice,
  };
}

function unique(items: string[]): string[] {
  return [...new Set(items.filter((item) => item.trim().length > 0))];
}

/** The measured light wins on the score; the model can add what it saw. */
function mergeLighting(measured: LightingReport | null, model: LightingReport): LightingReport {
  if (!measured) return model;
  return {
    score: Math.min(measured.score, model.score + 10),
    level: measured.level,
    issues: unique([...measured.issues, ...model.issues]).slice(0, 6),
    advice: unique([...measured.advice, ...model.advice]).slice(0, 6),
  };
}

const PENALTY: Record<Severity, number> = { minor: 3, moderate: 7, major: 14 };

export function scoreFrom(defects: Defect[]): number {
  const total = defects.reduce((sum, defect) => sum + PENALTY[defect.severity], 0);
  return Math.max(0, Math.min(100, 100 - total));
}

type InspectionRow = {
  id: string;
  user_id: string;
  vin: string;
  panel: string;
  payload: string;
  score: number;
  provider: string;
  created_at: string;
};

function serializeInspection(row: InspectionRow): BodyInspection {
  return JSON.parse(row.payload) as BodyInspection;
}

export async function inspectBody(
  userId: string,
  vin: string,
  panel: string,
  image: Uint8Array,
): Promise<BodyInspection> {
  const cleanPanel = BODY_GUIDE.shots.some((shot) => shot.panel === panel) ? panel : "Front";
  const [answer, stats] = await Promise.all([askBodyVision(image, cleanPanel), measureImage(image)]);
  const measured = stats ? measuredLighting(stats) : null;

  let defects: Defect[] = [];
  let lighting: LightingReport;
  let paintFindings: PaintFinding[] = [];
  let paintMatch: number;
  let summary: string;

  if (answer) {
    const rawDefects = Array.isArray(answer.defects) ? answer.defects : [];
    defects = rawDefects.slice(0, 12).map((item, index) => {
      const type = DEFECT_TYPES.find((known) => known.toLowerCase() === String(item.type ?? "").toLowerCase()) ?? String(item.type ?? "Scratch");
      return {
        id: `d${index + 1}`,
        panel: cleanPanel,
        type,
        severity: severityOf(item.severity),
        confidence: Number(Math.max(0, Math.min(1, Number(item.confidence ?? 0.7))).toFixed(2)),
        note: String(item.note ?? "").slice(0, 160),
        box: clampBox(item.box),
        paintMark: item.paintMark === true || type === "Overspray" || type === "Repaint",
      };
    });

    const score = Math.max(0, Math.min(100, Number(answer.lighting?.score ?? 70)));
    const modelLighting: LightingReport = {
      score: Number(score.toFixed(0)),
      level: score >= 80 ? "good" : score >= 60 ? "fair" : "poor",
      issues: (answer.lighting?.issues ?? []).map(String).slice(0, 5),
      advice: (answer.lighting?.advice ?? []).map(String).slice(0, 5),
    };
    if (modelLighting.advice.length === 0 && score < BODY_GUIDE.minLighting) {
      modelLighting.advice = ["Re-shoot this panel in soft, even light with the light across the surface."];
    }
    lighting = mergeLighting(measured, modelLighting);

    const rawFindings = answer.paint?.findings ?? [];
    paintFindings = rawFindings
      .map((item) => ({
        panel: cleanPanel,
        verdict: (["original", "repainted", "overspray", "blend"].includes(String(item.verdict))
          ? String(item.verdict)
          : "original") as PaintVerdict,
        confidence: Number(Math.max(0, Math.min(1, Number(item.confidence ?? 0.6))).toFixed(2)),
        note: String(item.note ?? "").slice(0, 160),
      }))
      .slice(0, 6);
    paintMatch = Math.max(0, Math.min(100, Number(answer.paint?.matchPercent ?? 100)));
    summary = String(answer.summary ?? "").slice(0, 240) || "Body scan complete.";
  } else {
    const demo = demoInspection(image, cleanPanel, vin);
    defects = demo.defects;
    lighting = measured ?? demo.lighting;
    paintFindings = defects
      .filter((defect) => defect.paintMark)
      .map((defect) => ({
        panel: cleanPanel,
        verdict: (defect.type === "Overspray" ? "overspray" : defect.type === "Repaint" ? "repainted" : "repainted") as PaintVerdict,
        confidence: defect.confidence,
        note: defect.note,
      }));
    paintMatch = Math.max(58, 100 - paintFindings.length * 11);
    summary = demo.summary;
  }

  const inspection: BodyInspection = {
    id: `ins_${crypto.randomUUID()}`,
    vin,
    panel: cleanPanel,
    score: scoreFrom(defects),
    provider: answer ? "vision" : "demo",
    defects,
    paint: { matchPercent: Math.round(paintMatch), findings: paintFindings },
    lighting,
    summary,
    retake: lighting.score < BODY_GUIDE.minLighting,
    metrics: stats,
    createdAt: now(),
    synthetic: answer === null,
    guideVersion: BODY_GUIDE.version,
  };

  await db
    .query(
      `INSERT INTO inspections (id, user_id, vin, panel, payload, score, provider, created_at)
       VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8)`,
    )
    .run(
    inspection.id,
      userId,
      inspection.vin,
      inspection.panel,
      JSON.stringify(inspection),
      inspection.score,
      inspection.provider,
      inspection.createdAt,
    );

  return inspection;
}

export async function getInspection(id: string, userId: string): Promise<BodyInspection> {
  const row = (await db
    .query("SELECT * FROM inspections WHERE id = ?1 AND user_id = ?2")
    .get(id, userId)) as InspectionRow | null;
  if (!row) throw new HttpError(404, "Inspection not found.");
  return serializeInspection(row);
}

export async function inspectionHistory(vin: string, userId: string): Promise<BodyInspection[]> {
  const rows = (await db
    .query("SELECT * FROM inspections WHERE vin = ?1 AND user_id = ?2 ORDER BY created_at DESC")
    .all(vin.toUpperCase(), userId)) as InspectionRow[];
  return rows.map(serializeInspection);
}
