import { SQL } from "bun";

/**
 * Supabase Postgres. Bun has a built-in Postgres client, so the API still has
 * no npm dependencies. Connection settings come from backend/.env:
 *   PGHOST, PGPORT, PGUSER, PGPASSWORD, PGDATABASE
 */
export const sql = new SQL({
  hostname: process.env.PGHOST ?? "aws-0-ap-south-1.pooler.supabase.com",
  port: Number(process.env.PGPORT ?? 5432),
  username: process.env.PGUSER ?? "postgres.aseykjnciaapbeskteck",
  password: process.env.PGPASSWORD ?? "",
  database: process.env.PGDATABASE ?? "postgres",
  max: 10,
  idleTimeout: 30,
});

/** The old code used ?1 style placeholders. Postgres uses $1. */
const pgText = (text: string) => text.replace(/\?(\d+)/g, (_match, n: string) => `$${n}`);

/**
 * Small async stand-in for the old bun:sqlite helper, so the call sites keep
 * their shape and only need an await.
 */
export const db = {
  query(text: string) {
    const query = pgText(text);
    return {
      get: async (...params: unknown[]) =>
        ((await sql.unsafe(query, params as never[]))[0] ?? null) as Record<string, unknown> | null,
      all: async (...params: unknown[]) =>
        (await sql.unsafe(query, params as never[])) as Record<string, unknown>[],
      run: async (...params: unknown[]) => (await sql.unsafe(query, params as never[])) as unknown[],
    };
  },
};

export const now = (): string => new Date().toISOString();

export type Listing = {
  vin: string;
  price: number;
  mileage: number;
  image_key: string;
  status: string;
  recent_note: string;
  seller: string;
};

/** Demo inventory. The photos in the app are keyed by image_key. */
const SEED_LISTINGS: Listing[] = [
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

const SCHEMA = `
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

CREATE INDEX IF NOT EXISTS sessions_user ON sessions(user_id);
CREATE INDEX IF NOT EXISTS saved_user ON saved(user_id);
CREATE INDEX IF NOT EXISTS scans_user ON scans(user_id);
`;

/**
 * The API is the only client of these tables (it uses the Postgres role).
 * Row level security stays on with no policies, so the public anon key cannot
 * read or write them directly.
 */
const TABLES = ["users", "sessions", "listings", "reports", "saved", "plates", "inspections", "scans"];

export async function ensureSchema(): Promise<void> {
  await sql.unsafe(SCHEMA);
  for (const table of TABLES) {
    await sql.unsafe(`ALTER TABLE ${table} ENABLE ROW LEVEL SECURITY`);
  }
}

export async function seedListings(): Promise<void> {
  for (const listing of SEED_LISTINGS) {
    await db
      .query(
        `INSERT INTO listings (vin, price, mileage, image_key, status, recent_note, seller, created_at)
         VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8)
         ON CONFLICT (vin) DO NOTHING`,
      )
      .run(
        listing.vin,
        listing.price,
        listing.mileage,
        listing.image_key,
        listing.status,
        listing.recent_note,
        listing.seller,
        now(),
      );
  }
}

export async function listingFor(vin: string): Promise<Listing | null> {
  const row = await db.query("SELECT * FROM listings WHERE vin = ?1").get(vin);
  return (row as Listing | null) ?? null;
}

export async function marketplace(): Promise<Listing[]> {
  return (await db.query("SELECT * FROM listings ORDER BY price ASC").all()) as Listing[];
}
