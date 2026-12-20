import type { NextConfig } from "next";

// 本地默认指向 127.0.0.1:8080；容器内由构建参数注入 http://backend:8080
const backendOrigin = process.env.BACKEND_ORIGIN ?? "http://127.0.0.1:8080";

const nextConfig: NextConfig = {
  output: "standalone",
  async rewrites() {
    return [
      { source: "/api/:path*", destination: `${backendOrigin}/api/:path*` },
      { source: "/demo/:path*", destination: `${backendOrigin}/demo/:path*` },
      { source: "/results/:path*", destination: `${backendOrigin}/results/:path*` },
    ];
  },
};

export default nextConfig;
