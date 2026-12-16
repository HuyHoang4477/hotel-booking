import { NextRequest, NextResponse } from "next/server";
import { decodeJwtPayload, isExpired } from "@/lib/auth/jwt";

const ACCESS_TOKEN_COOKIE = "hbs_access_token";
const REFRESH_TOKEN_COOKIE = "hbs_refresh_token";

/**
 * Ma tran bao ve route (UX-level redirect som):
 *  - /account/**  -> GUEST, STAFF, ADMIN
 *  - /staff/**    -> STAFF, ADMIN
 *  - /admin/**    -> chi ADMIN
 *
 * Neu access token vua het han (sau 30 phut) nhung refresh token (7 ngay) van
 * con han voi role hop le, cho phep di qua de cac Route Handler tu dong refresh
 * phien ma khong da nguoi dung ra /login dot ngot.
 */
const ROUTE_RULES: { prefix: string; allowedRoles: string[] }[] = [
    { prefix: "/admin", allowedRoles: ["ROLE_ADMIN"] },
    { prefix: "/staff", allowedRoles: ["ROLE_STAFF", "ROLE_ADMIN"] },
    { prefix: "/account", allowedRoles: ["ROLE_GUEST", "ROLE_STAFF", "ROLE_ADMIN"] },
    { prefix: "/book", allowedRoles: ["ROLE_GUEST", "ROLE_STAFF", "ROLE_ADMIN"] },
];

export function middleware(request: NextRequest) {
    const rule = ROUTE_RULES.find((r) => request.nextUrl.pathname.startsWith(r.prefix));
    if (!rule) {
        return NextResponse.next();
    }

    const accessToken = request.cookies.get(ACCESS_TOKEN_COOKIE)?.value;
    const accessPayload = accessToken ? decodeJwtPayload(accessToken) : null;
    const accessValid =
        accessPayload &&
        accessPayload.type === "ACCESS" &&
        !isExpired(accessPayload) &&
        rule.allowedRoles.includes(accessPayload.role);

    const refreshToken = request.cookies.get(REFRESH_TOKEN_COOKIE)?.value;
    const refreshPayload = refreshToken ? decodeJwtPayload(refreshToken) : null;
    const refreshValid =
        refreshPayload &&
        refreshPayload.type === "REFRESH" &&
        !isExpired(refreshPayload) &&
        rule.allowedRoles.includes(refreshPayload.role);

    if (!accessValid && !refreshValid) {
        const loginUrl = new URL("/login", request.url);
        loginUrl.searchParams.set("redirectTo", request.nextUrl.pathname + request.nextUrl.search);
        return NextResponse.redirect(loginUrl);
    }

    return NextResponse.next();
}

export const config = {
    matcher: ["/admin/:path*", "/staff/:path*", "/account/:path*", "/book/:path*"],
};
