# syntax=docker/dockerfile:1

# =============================================================================
# Stage 1 — build the static bundle
# =============================================================================
FROM node:22-alpine AS build

WORKDIR /build

# Lockfile first, same caching principle as the backend: `npm ci` becomes a
# layer keyed only on the manifests, so editing a component does not reinstall
# the dependency tree.
#
# `npm ci` rather than `npm install`: it installs exactly the lockfile, fails
# if the two disagree, and is reproducible — which is what an image build wants.
COPY package.json package-lock.json ./
RUN npm ci

COPY . .

# Runs `tsc && vite build`, so a type error fails the image build.
RUN npm run build

# =============================================================================
# Stage 2 — serve it
#
# nginx does two jobs here: serve the bundle, and reverse-proxy the backend so
# the browser only ever talks to one origin. See nginx.conf.
# =============================================================================
FROM nginx:alpine AS runtime

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /build/dist /usr/share/nginx/html

EXPOSE 80

# 127.0.0.1, deliberately not "localhost". /usr/bin/wget here is busybox, and
# localhost resolves to both 127.0.0.1 and ::1 — busybox tries the IPv6 address
# first, while nginx binds 0.0.0.0:80 and so is IPv4-only. The result is a
# container that serves every request correctly while reporting itself
# unhealthy, which is a genuinely confusing way to fail.
HEALTHCHECK --interval=10s --timeout=3s --start-period=5s --retries=3 \
    CMD wget -qO- http://127.0.0.1/ > /dev/null 2>&1 || exit 1
