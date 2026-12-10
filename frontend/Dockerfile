# Stage 1: Build static SPA bundle
FROM node:22.14.0-alpine3.21 AS builder
WORKDIR /workspace

COPY package.json package-lock.json ./
RUN npm ci

ARG VITE_API_BASE_URL=/api/v1
ARG VITE_POLL_INTERVAL_MS=5000
ARG VITE_GRAFANA_URL=http://localhost:3000
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL
ENV VITE_POLL_INTERVAL_MS=$VITE_POLL_INTERVAL_MS
ENV VITE_GRAFANA_URL=$VITE_GRAFANA_URL

COPY . .
RUN npm run build

# Stage 2: Unprivileged Nginx runtime serving static SPA on port 8080
FROM nginxinc/nginx-unprivileged:1.27.3-alpine3.20
COPY --from=builder /workspace/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --retries=5 --start-period=10s \
  CMD wget -q --spider http://127.0.0.1:8080/ || exit 1
