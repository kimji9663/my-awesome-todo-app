/** Spring Boot 백엔드 주소 (backend/). 운영에서는 BACKEND_URL 환경변수로 지정 */
const backendUrl = process.env.BACKEND_URL ?? "http://localhost:8080"

/** @type {import('next').NextConfig} */
const nextConfig = {
  typescript: {
    ignoreBuildErrors: true,
  },
  images: {
    unoptimized: true,
  },
  // 브라우저는 지금처럼 같은 주소의 /api/* 를 부르고, Next.js 가 백엔드로 넘겨 줌.
  // 같은 출처로 보이므로 CORS 설정이 필요 없고 session 쿠키도 그대로 오감.
  async rewrites() {
    return [
      {
        source: "/api/:path*",
        destination: `${backendUrl}/api/:path*`,
      },
    ]
  },
}

export default nextConfig
