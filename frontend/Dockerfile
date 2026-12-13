# syntax=docker/dockerfile:1

# ---- build: compile the Angular application ----
FROM node:24-alpine AS build
WORKDIR /app
# dependencies first: this layer stays cached until the lock file changes
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build

# ---- serve: static files and reverse proxy, nginx running as an unprivileged user ----
FROM nginxinc/nginx-unprivileged:1.29-alpine
# rendered with envsubst when the container starts
COPY nginx/default.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist/frontend/browser /usr/share/nginx/html

ENV PORT=8080 \
    BACKEND_URL=http://backend:8080 \
    PROXY_HOST='$http_host'

EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=3s --start-period=5s --retries=3 \
  CMD wget -qO- "http://127.0.0.1:${PORT}/healthz" || exit 1
