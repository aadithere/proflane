import { handleRequest, prepare } from "./app";

const PORT = Number(process.env.PORT ?? 8787);
const HOST = process.env.HOST ?? "0.0.0.0";

await prepare();

const server = Bun.serve({
  port: PORT,
  hostname: HOST,
  fetch: handleRequest,
});

console.log(`Proflane API on http://localhost:${server.port}`);
console.log(`Database: Supabase Postgres (${process.env.PGHOST ?? "default pooler"})`);
console.log(
  `Vision provider: ${process.env.VISION_API_KEY ? "configured" : "demo mode (set VISION_API_KEY to read real photos)"}`,
);
