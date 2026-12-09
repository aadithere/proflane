import { createHash } from "node:crypto";
import { listingFor, now } from "./db";
import { cachedPayload, savePayloadSection, type Decode } from "./vin";

export type ReportRow = { label: string; value: string; tone?: "success" | "warning" | "error" };

/** Bump when the report shape or the generated numbers change, so cached rows are rebuilt. */
export const REPORT_VERSION = 4;

export type VehicleReport = {
  vin: string;
  name: string;
  make: string;
  model: string;
  year: number;
  bodyClass: string;
  engine: string;
  fuel: string;
  drive: string;
  plant: string;
  status: "Clean" | "Service Due";
  score: number;
  miles: number;
  milesLabel: string;
  price: number | null;
  priceLabel: string | null;
  threeYearCost: number;
  threeYearCostLabel: string;
  recentNote: string;
  imageKey: string;
  history: ReportRow[];
  condition: ReportRow[];
  costs: ReportRow[];
  checkedAt: string;
  decodeSource: "nhtsa" | "offline";
  /** History, condition and cost numbers are generated from the VIN. Only the decode is real data. */
  synthetic: boolean;
  version: number;
};

function seedFrom(vin: string): number {
  return parseInt(createHash("sha256").update(vin).digest("hex").slice(0, 8), 16);
}

function rng(seed: number): () => number {
  let state = seed >>> 0;
  return () => {
    state = (state + 0x6d2b79f5) >>> 0;
    let t = state;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

function between(next: () => number, min: number, max: number, step = 1): number {
  return Math.round((min + next() * (max - min)) / step) * step;
}

const money = (value: number): string => `$${value.toLocaleString("en-US")}`;
const miles = (value: number): string => `${value.toLocaleString("en-US")} mi`;

export function titleCase(text: string): string {
  return text
    .toLowerCase()
    .split(/(\s|-)/)
    .map((part) => (part.length > 1 ? part[0].toUpperCase() + part.slice(1) : part))
    .join("");
}

async function imageKeyFor(decode: Decode): Promise<string> {
  const listing = await listingFor(decode.vin);
  if (listing) return listing.image_key;
  const body = `${decode.bodyClass} ${decode.vehicleType}`.toLowerCase();
  if (body.includes("suv") || body.includes("utility") || body.includes("truck")) return "rav4";
  if (body.includes("sedan") || body.includes("car")) return "civic";
  return "cx5";
}

/**
 * Build the verification report for a decoded VIN.
 * The registration details are real (NHTSA). The history, condition and cost
 * numbers are generated deterministically from the VIN, so they are stable per car.
 */
export async function buildReport(
  decode: Decode,
  options: { useCache?: boolean } = {},
): Promise<VehicleReport> {
  const vin = decode.vin;

  if (options.useCache !== false) {
    const cached = (await cachedPayload(vin))?.report as VehicleReport | undefined;
    if (cached && cached.decodeSource === decode.source && cached.version === REPORT_VERSION) {
      return cached;
    }
  }

  const listing = await listingFor(vin);
  const next = rng(seedFrom(vin));
  const score = between(next, 82, 97);
  const ownerCount = between(next, 1, 3);
  // Keep the generated history in step with the badge the listing shows.
  const cleanListing = listing?.status === "Clean";
  const accidents = cleanListing ? 0 : score < 88 ? 1 : 0;
  const visits = between(next, 4, 9);
  const mileage = listing?.mileage ?? between(next, 24000, 62000, 10);
  const twelveMonthCost = between(next, 420, 900, 10);
  const threeYearCost = Math.round((twelveMonthCost * 3.1) / 10) * 10;
  const paintDepth = (4 + next() * 0.6).toFixed(1);
  // A listing that is already flagged for service must carry at least one open item.
  let recalls = score > 90 ? 0 : 1;
  if (listing?.status === "Service Due") recalls = Math.max(recalls, 1);
  if (cleanListing) recalls = 0;
  // A seeded listing is the source of truth for its own badge.
  const status: VehicleReport["status"] = listing
    ? (listing.status as VehicleReport["status"])
    : score >= 88 && accidents === 0 && recalls === 0
      ? "Clean"
      : "Service Due";
  const year = decode.year || 0;
  const make = decode.make ? titleCase(decode.make) : "Unknown";
  const name = `${year || "Unknown"} ${make}${decode.model ? ` ${decode.model}` : ""}`.trim();
  const nextWear =
    recalls > 0 ? "Open recall service (~2k mi)" : score > 92 ? "Tires (~12k mi)" : "Front brakes (~8k mi)";
  const trapRisk = score >= 90 && accidents === 0 ? "Low" : score >= 85 ? "Medium" : "High";

  const report: VehicleReport = {
    vin,
    name,
    make,
    model: decode.model,
    year,
    bodyClass: decode.bodyClass,
    engine: decode.engine,
    fuel: decode.fuel,
    drive: decode.drive,
    plant: [decode.plant, decode.plantCountry].filter(Boolean).join(", "),
    status,
    score,
    miles: mileage,
    milesLabel: miles(mileage),
    price: listing?.price ?? null,
    priceLabel: listing ? money(listing.price) : null,
    threeYearCost,
    threeYearCostLabel: money(threeYearCost),
    recentNote: listing?.recent_note ?? `Est. ${money(twelveMonthCost)}/yr`,
    imageKey: await imageKeyFor(decode),
    history: [
      { label: "Title status", value: accidents === 0 ? "Clean" : "Prior damage reported", tone: accidents === 0 ? "success" : "warning" },
      { label: "Previous owners", value: `${ownerCount} private` },
      { label: "Accidents", value: accidents === 0 ? "0 reported" : `${accidents} reported`, tone: accidents === 0 ? "success" : "error" },
      { label: "Odometer", value: `Verified · ${miles(mileage)}` },
      { label: "Service records", value: `${visits} dealer visits` },
    ],
    condition: [
      { label: "Overall score", value: `${score} / 100` },
      { label: "Chassis & frame", value: accidents === 0 ? "Unaltered" : "Repaired section" },
      { label: "Paint depth", value: `Original · ${paintDepth} mil` },
      { label: "Open recalls", value: recalls === 0 ? "0 active" : `${recalls} active`, tone: recalls === 0 ? "success" : "warning" },
    ],
    costs: [
      { label: "Next 12 months", value: `${money(twelveMonthCost)} est.` },
      { label: "3-year forecast", value: `${money(threeYearCost)} est.` },
      { label: "Upcoming wear", value: nextWear },
      { label: "Trap risk", value: trapRisk, tone: trapRisk === "Low" ? "success" : trapRisk === "Medium" ? "warning" : "error" },
    ],
    checkedAt: now(),
    decodeSource: decode.source,
    synthetic: true,
    version: REPORT_VERSION,
  };

  await savePayloadSection(vin, "report", report);
  return report;
}

export async function cachedReport(vin: string): Promise<VehicleReport | null> {
  const payload = await cachedPayload(vin);
  const report = payload?.report as VehicleReport | undefined;
  return report ?? null;
}
