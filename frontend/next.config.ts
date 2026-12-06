import type { NextConfig } from "next";

// The browser calls /api/... on the frontend origin; Next.js forwards it to the Spring Boot backend (no CORS needed).
const backendUrl = process.env.BACKEND_URL ?? "http://localhost:8080";

const nextConfig: NextConfig = {
  async rewrites() {
    return [{ source: "/api/:path*", destination: `${backendUrl}/api/:path*` }];
  },
};

export default nextConfig;
