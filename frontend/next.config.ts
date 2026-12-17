import type { NextConfig } from "next";

// The browser calls /api/... on the frontend origin; Next.js forwards it to the Spring Boot backend (no CORS needed).
const backendUrl = process.env.BACKEND_URL ?? "http://localhost:8080";

const nextConfig: NextConfig = {
  // Dev only: lets a second test player use http://127.0.0.1:3000 (separate cookies from localhost).
  allowedDevOrigins: ["127.0.0.1"],
  async rewrites() {
    return [
      { source: "/api/:path*", destination: `${backendUrl}/api/:path*` },
      // M4.4 realtime: the WebSocket upgrade is proxied too, so the browser only ever talks to one origin.
      { source: "/ws", destination: `${backendUrl}/ws` },
      // ADR-002 Google sign-in: start and callback of the OpenID Connect flow are handled by the backend.
      { source: "/oauth2/:path*", destination: `${backendUrl}/oauth2/:path*` },
      { source: "/login/oauth2/:path*", destination: `${backendUrl}/login/oauth2/:path*` },
    ];
  },
};

export default nextConfig;
