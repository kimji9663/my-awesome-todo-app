import { NextResponse } from "next/server";
import type { NextRequest } from "next/server";
import { jwtVerify } from "jose";
import { SESSION_COOKIE } from "@/lib/auth-token";

function getSecretBytes(): Uint8Array {
  const s = process.env.AUTH_SECRET;
  if (!s || s.length < 32) {
    throw new Error("AUTH_SECRET must be set and at least 32 characters");
  }
  return new TextEncoder().encode(s);
}

export async function middleware(request: NextRequest) {
  const { pathname } = request.nextUrl;

  if (
    pathname.startsWith("/_next") ||
    pathname.startsWith("/favicon")
  ) {
    return NextResponse.next();
  }

  // `public/` 정적 파일 (확장자 있는 경로는 로그인 없이 제공)
  if (/\.[a-z0-9]+$/i.test(pathname)) {
    return NextResponse.next();
  }

  const token = request.cookies.get(SESSION_COOKIE)?.value;

  if (pathname.startsWith("/login") || pathname.startsWith("/register")) {
    if (token) {
      try {
        await jwtVerify(token, getSecretBytes());
        return NextResponse.redirect(new URL("/", request.url));
      } catch {
        // invalid session cookie — allow login page
      }
    }
    return NextResponse.next();
  }

  if (!token) {
    return NextResponse.redirect(new URL("/login", request.url));
  }

  try {
    await jwtVerify(token, getSecretBytes());
    return NextResponse.next();
  } catch {
    return NextResponse.redirect(new URL("/login", request.url));
  }
}

// /api/* 는 Spring Boot 백엔드로 넘어가고 인증도 백엔드가 검사하므로 제외.
// 페이지 이동만 여기서 확인 (백엔드와 같은 AUTH_SECRET 으로 토큰 검증)
export const config = {
  matcher: ["/((?!api/|_next/static|_next/image).*)"],
};
