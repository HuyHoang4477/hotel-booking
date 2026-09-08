import { cookies } from "next/headers";
import { decodeJwtPayload, isExpired, type JwtPayload } from "./jwt";
import { ACCESS_TOKEN_COOKIE } from "./cookies";

export interface SessionUser {
    userId: number;
    email: string;
    role: JwtPayload["role"];
    assignedHotelId?: number;
}

/** Dung trong Server Component / Route Handler de biet ai dang dang nhap (chi doc, khong ghi). */
export function getSession(): SessionUser | null {
    const token = cookies().get(ACCESS_TOKEN_COOKIE)?.value;
    if (!token) return null;

    const payload = decodeJwtPayload(token);
    if (!payload || payload.type !== "ACCESS" || isExpired(payload)) return null;

    return { userId: payload.uid, email: payload.sub, role: payload.role, assignedHotelId: payload.hid };
}

/** Lay access token tho de gan vao header Authorization khi goi thang backend tu server (xem server-client.ts). */
export function getAccessToken(): string | null {
    const token = cookies().get(ACCESS_TOKEN_COOKIE)?.value;
    if (!token) return null;

    const payload = decodeJwtPayload(token);
    if (!payload || isExpired(payload)) return null;

    return token;
}