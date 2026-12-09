import { handleRequest } from "../backend/src/app";

// Vercel runs this file as one function (Bun runtime, set in vercel.json).
// vercel.json rewrites every API path here and passes the original path in `p`.
Bun.serve({
  async fetch(request: Request): Promise<Response> {
    const url = new URL(request.url);
    const prefixes = ["/api/server", "/api/server/", "/api/index", "/api/index/"];

    if (prefixes.includes(url.pathname)) {
      // Rebuild the path the client asked for, so the router sees /api/... and /health.
      const original = url.searchParams.get("p") ?? "";
      url.search = "";
      url.pathname = `/${original}`.replace(/\/+$/, "") || "/";
      return handleRequest(new Request(url, request));
    }

    return handleRequest(request);
  },
});
