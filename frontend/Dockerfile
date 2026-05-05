# =========================================
# Stage 1: Build the Angular Application
# =========================================

# Use a lightweight Node.js image for building
FROM node:20-alpine AS builder

# Set the working directory inside the container
WORKDIR /app

# Copy package-related files first to leverage Docker's caching mechanism
COPY package.json package-lock.json ./

# Install project dependencies (npm install handles cross-version lock file differences)
RUN --mount=type=cache,target=/root/.npm npm install

# Copy the rest of the application source code into the container
COPY . .

# Build the Angular application
ARG BUILD_CONFIG=development
ARG API_URL=http://localhost:8080
ENV API_URL=${API_URL}
RUN npm run build -- --configuration ${BUILD_CONFIG}

# =============================================
# Stage 2: Prepare Nginx to Serve Static Files
# =============================================

FROM nginxinc/nginx-unprivileged:alpine AS runner

# Use a built-in non-root user for security best practices
USER nginx

# Copy custom Nginx config
COPY nginx.conf /etc/nginx/nginx.conf

# Copy the static build output from the build stage to Nginx's default HTML serving directory
COPY --chown=nginx:nginx --from=builder /app/dist/*/browser /usr/share/nginx/html

# Expose the port to allow HTTP traffic
EXPOSE 8087

# Start Nginx directly with custom config
ENTRYPOINT ["nginx", "-c", "/etc/nginx/nginx.conf"]
CMD ["-g", "daemon off;"]
