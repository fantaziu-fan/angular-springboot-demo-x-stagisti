# --- Stage 1: build ---
FROM node:20-alpine AS build

WORKDIR /app

# Copy package files first to leverage layer caching for npm install
COPY package.json package-lock.json ./
RUN npm ci --prefer-offline

# Copy source and build for production
COPY . .
RUN npx ng build --configuration production

# --- Stage 2: serve ---
FROM nginx:alpine AS serve

# Remove default nginx static assets
RUN rm -rf /usr/share/nginx/html/*

# Angular `application` builder outputs static browser assets in `/browser`.
COPY --from=build /app/dist/opentrivia-frontend/browser /usr/share/nginx/html

# Custom nginx config: serve on port 80, redirect all unknown routes to index.html (SPA routing)
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80
