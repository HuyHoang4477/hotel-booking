import { NextRequest, NextResponse } from "next/server";
import { decodeJwtPayload, isExpired } from "@/lib/auth/jwt";

const ACCESS_TOKEN_COOKIE = "hbs_access_token";

/**
 * Ma tran bao ve route - phai khop voi ma tran vai tro muc 6.1 tai lieu
 * thiet ke backend:
 *  - /account/**  -> GUEST, STAFF, ADMIN (ai dang nhap cung xem duoc trang tai khoan)
 *  - /staff/**    -> STAFF, ADMIN
 *  - /admin/**    -> chi ADMIN
 *
 * LUU Y: day CHI LA UX-level protection (redirect som, tranh nguoi dung
 * thay trang bi chan sau khi da render). Quyen truy cap DU LIEU THAT SU
 * van do backend quyet dinh qua @PreAuthorize tren tung API - xem
 * jwt.ts de biet ly do middleware khong the (va khong nen) la lop bao mat.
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

    const token = request.cookies.get(ACCESS_TOKEN_COOKIE)?.value;
    const payload = token ? decodeJwtPayload(token) : null;
    const authorized = payload && payload.type === "ACCESS" && !isExpired(payload)
        && rule.allowedRoles.includes(payload.role);

    if (!authorized) {
        const loginUrl = new URL("/login", request.url);
        // Giu nguyen ca query string (vi du /book?roomTypeId=...) de sau khi
        // dang nhap xong, nguoi dung quay lai dung trang voi du lua chon ban dau.
        loginUrl.searchParams.set("redirectTo", request.nextUrl.pathname + request.nextUrl.search);
        return NextResponse.redirect(loginUrl);
    }

    return NextResponse.next();
}

export const config = {
    matcher: ["/admin/:path*", "/staff/:path*", "/account/:path*", "/book/:path*"],
};