FROM oven/bun:1.4-alpine

WORKDIR /app

# No dependencies: the API uses Bun built-ins only.
COPY package.json ./
COPY src ./src

ENV HOST=0.0.0.0
ENV PORT=8787
EXPOSE 8787

HEALTHCHECK --interval=30s --timeout=5s --start-period=20s \
  CMD wget -qO- http://127.0.0.1:8787/health || exit 1

CMD ["bun", "run", "src/server.ts"]
