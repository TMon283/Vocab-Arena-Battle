import type { NextConfig } from "next";

// The browser calls /api/... on the frontend origin; Next.js forwards it to the Spring Boot backend (no CORS needed).
const backendUrl = process.env.BACKEND_URL ?? "http://localhost:8080";

const nextConfig: NextConfig = {
  async rewrites() {
    return [
      { source: "/api/:path*", destination: `${backendUrl}/api/:path*` },
      // ADR-002 Google sign-in: start and callback of the OpenID Connect flow are handled by the backend.
      { source: "/oauth2/:path*", destination: `${backendUrl}/oauth2/:path*` },
      { source: "/login/oauth2/:path*", destination: `${backendUrl}/login/oauth2/:path*` },
    ];
  },
};

export default nextConfig;
