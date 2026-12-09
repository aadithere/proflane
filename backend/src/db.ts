import { Database } from "bun:sqlite";
import { mkdirSync } from "node:fs";
import { join } from "node:path";

const dataDir = process.env.PROFLANE_DATA_DIR ?? join(import.meta.dir, "..", "data");
mkdirSync(dataDir, { recursive: true });

export const db = new Database(join(dataDir, "proflane.db"), { create: true });
db.exec("PRAGMA journal_mode = WAL;");
db.exec("PRAGMA foreign_keys = ON;");

db.exec(`
CREATE TABLE IF NOT EXISTS users (
  id            TEXT PRIMARY KEY,
  name          TEXT NOT NULL,
  email         TEXT NOT NULL UNIQUE,
  password_hash TEXT,
  provider      TEXT NOT NULL DEFAULT 'password',
  plan          TEXT NOT NULL DEFAULT 'Buyer Pass',
  reports_left  INTEGER NOT NULL DEFAULT 10,
  created_at    TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS sessions (
  token      TEXT PRIMARY KEY,
  user_id    TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS listings (
  vin         TEXT PRIMARY KEY,
  price       INTEGER NOT NULL,
  mileage     INTEGER NOT NULL,
  image_key   TEXT NOT NULL,
  status      TEXT NOT NULL,
  recent_note TEXT NOT NULL,
  seller      TEXT NOT NULL,
  created_at  TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS reports (
  vin        TEXT PRIMARY KEY,
  payload    TEXT NOT NULL,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS saved (
  user_id    TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  vin        TEXT NOT NULL,
  created_at TEXT NOT NULL,
  PRIMARY KEY (user_id, vin)
);

CREATE TABLE IF NOT EXISTS plates (
  plate       TEXT PRIMARY KEY,
  region      TEXT NOT NULL DEFAULT '',
  vin         TEXT NOT NULL,
  source      TEXT NOT NULL DEFAULT 'seed',
  confidence  REAL NOT NULL DEFAULT 0.9,
  verified_at TEXT NOT NULL,
  lookups     INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS plates_vin ON plates(vin);

CREATE TABLE IF NOT EXISTS inspections (
  id         TEXT PRIMARY KEY,
  user_id    TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  vin        TEXT NOT NULL,
  panel      TEXT NOT NULL,
  payload    TEXT NOT NULL,
  score      INTEGER NOT NULL,
  provider   TEXT NOT NULL DEFAULT 'demo',
  created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS inspections_vin ON inspections(vin);

CREATE TABLE IF NOT EXISTS scans (
  id         TEXT PRIMARY KEY,
  user_id    TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  vin        TEXT,
  step       INTEGER NOT NULL DEFAULT 0,
  shape      TEXT,
  vin_scan   TEXT,
  plate      TEXT,
  status     TEXT NOT NULL DEFAULT 'in_progress',
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL
);
`);

/** Demo inventory. The photos in the app are keyed by image_key. */
const SEED_LISTINGS = [
  {
    vin: "JM3KFBCM5M0148291",
    price: 22400,
    mileage: 38420,
    image_key: "cx5",
    status: "Clean",
    recent_note: "Est. $640/yr",
    seller: "Northgate Motors",
  },
  {
    vin: "2T3P1RFV8KW034812",
    price: 24900,
    mileage: 44900,
    image_key: "rav4",
    status: "Clean",
    recent_note: "Est. $510/yr",
    seller: "Cedar Auto Group",
  },
  {
    vin: "2HGFC2F69LH519034",
    price: 18750,
    mileage: 52180,
    image_key: "civic",
    status: "Service Due",
    recent_note: "Brakes due",
    seller: "Lakeside Cars",
  },
];

const insertListing = db.query(
  `INSERT OR IGNORE INTO listings (vin, price, mileage, image_key, status, recent_note, seller, created_at)
   VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8)`,
);

for (const listing of SEED_LISTINGS) {
  insertListing.run(
    listing.vin,
    listing.price,
    listing.mileage,
    listing.image_key,
    listing.status,
    listing.recent_note,
    listing.seller,
    new Date().toISOString(),
  );
}

export type Listing = {
  vin: string;
  price: number;
  mileage: number;
  image_key: string;
  status: string;
  recent_note: string;
  seller: string;
};

export function listingFor(vin: string): Listing | null {
  return (db.query("SELECT * FROM listings WHERE vin = ?1").get(vin) as Listing | null) ?? null;
}

export function marketplace(): Listing[] {
  return db.query("SELECT * FROM listings ORDER BY price ASC").all() as Listing[];
}

export function now(): string {
  return new Date().toISOString();
}
