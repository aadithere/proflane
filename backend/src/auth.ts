import { db, now } from "./db";

export type User = {
  id: string;
  name: string;
  email: string;
  provider: string;
  plan: string;
  reports_left: number;
  created_at: string;
};

export type PublicUser = Omit<User, "created_at"> & { createdAt: string };
export class HttpError extends Error {
  status: number;
  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;

function publicUser(user: User): PublicUser {
  return {
    id: user.id,
    name: user.name,
    email: user.email,
    provider: user.provider,
    plan: user.plan,
    reports_left: user.reports_left,
    createdAt: user.created_at,
  };
}

function newToken(): string {
  const bytes = crypto.getRandomValues(new Uint8Array(24));
  return Buffer.from(bytes).toString("base64url");
}

function newId(): string {
  return `usr_${crypto.randomUUID()}`;
}

export async function issueSession(userId: string): Promise<string> {
  const token = newToken();
  await db
    .query("INSERT INTO sessions (token, user_id, created_at) VALUES (?1, ?2, ?3)")
    .run(token, userId, now());
  return token;
}

export async function userForToken(token: string | null): Promise<User | null> {
  if (!token) return null;
  const row = (await db
    .query(`SELECT u.* FROM sessions s JOIN users u ON u.id = s.user_id WHERE s.token = ?1`)
    .get(token)) as User | null;
  return row ?? null;
}

export async function signOut(token: string | null): Promise<void> {
  if (!token) return;
  await db.query("DELETE FROM sessions WHERE token = ?1").run(token);
}

export async function signUp(input: {
  name?: string;
  email?: string;
  password?: string;
}): Promise<{ token: string; user: PublicUser }> {
  const name = (input.name ?? "").trim();
  const email = (input.email ?? "").trim().toLowerCase();
  const password = input.password ?? "";

  if (name.length < 2) throw new HttpError(400, "Enter your full name.");
  if (!EMAIL.test(email)) throw new HttpError(400, "Enter a valid email address.");
  if (password.length < 8) throw new HttpError(400, "Password must be at least 8 characters.");

  const exists = await db.query("SELECT id FROM users WHERE email = ?1").get(email);
  if (exists) throw new HttpError(409, "That email already has an account. Sign in instead.");

  const id = newId();
  const hash = await Bun.password.hash(password, { algorithm: "argon2id" });
  await db
    .query(
      `INSERT INTO users (id, name, email, password_hash, provider, plan, reports_left, created_at)
       VALUES (?1, ?2, ?3, ?4, 'password', 'Buyer Pass', 10, ?5)`,
    )
    .run(id, name, email, hash, now());

  const user = (await db.query("SELECT * FROM users WHERE id = ?1").get(id)) as User;
  return { token: await issueSession(id), user: publicUser(user) };
}

export async function signIn(input: {
  email?: string;
  password?: string;
}): Promise<{ token: string; user: PublicUser }> {
  const email = (input.email ?? "").trim().toLowerCase();
  const password = input.password ?? "";
  if (!email || !password) throw new HttpError(400, "Enter your email and password.");

  const user = (await db.query("SELECT * FROM users WHERE email = ?1").get(email)) as
    | (User & { password_hash: string | null })
    | null;
  if (!user || !user.password_hash) throw new HttpError(401, "Email or password is incorrect.");

  const ok = await Bun.password.verify(password, user.password_hash);
  if (!ok) throw new HttpError(401, "Email or password is incorrect.");

  return { token: await issueSession(user.id), user: publicUser(user) };
}

/** Apple / Google buttons: a demo session, no third-party call. */
export async function signInWithProvider(
  provider: string,
): Promise<{ token: string; user: PublicUser }> {
  const label = provider === "apple" ? "Apple" : "Google";
  const email = `alex.${label.toLowerCase()}@example.com`;
  let user = (await db.query("SELECT * FROM users WHERE email = ?1").get(email)) as User | null;
  if (!user) {
    const id = newId();
    await db
      .query(
        `INSERT INTO users (id, name, email, password_hash, provider, plan, reports_left, created_at)
         VALUES (?1, 'Alex Rivera', ?2, NULL, ?3, 'Buyer Pass', 10, ?4)`,
      )
      .run(id, email, provider === "apple" ? "apple" : "google", now());
    user = (await db.query("SELECT * FROM users WHERE id = ?1").get(id)) as User;
  }
  return { token: await issueSession(user.id), user: publicUser(user) };
}

export function me(user: User): PublicUser {
  return publicUser(user);
}
