import { cookies } from "next/headers";
import { decodeJwtPayload, isExpired } from "./jwt";
import { API_BASE_URL, ApiError } from "@/lib/api/client";
import type { AuthResponse } from "@/lib/api/types";

/**
 * QUAN TRONG: cac ham trong file nay chi duoc goi trong Route Handler
 * (app/api/.../route.ts) hoac Server Action ("use server") - day la 2 noi
 * DUY NHAT Next.js cho phep GHI cookie.
 */

export const ACCESS_TOKEN_COOKIE = "hbs_access_token";
export const REFRESH_TOKEN_COOKIE = "hbs_refresh_token";

const baseCookieOptions = {
    httpOnly: true, // JS phia trinh duyet KHONG doc duoc - chan XSS lay cap token
    // Chi bat Secure khi chay sau HTTPS (dat COOKIE_SECURE=true o production co TLS).
    // Tranh vo tinh chan cookie khi chay Docker Compose / localhost qua HTTP.
    secure: process.env.COOKIE_SECURE === "true",
    sameSite: "lax" as const,
    path: "/",
};

/** Luu access/refresh token vao httpOnly cookie, maxAge lay dung theo claim "exp" trong tung token. */
export function setAuthCookies(accessToken: string, refreshToken: string) {
    const cookieStore = cookies();
    const nowSeconds = Math.floor(Date.now() / 1000);

    const accessPayload = decodeJwtPayload(accessToken);
    const refreshPayload = decodeJwtPayload(refreshToken);

    cookieStore.set(ACCESS_TOKEN_COOKIE, accessToken, {
        ...baseCookieOptions,
        maxAge: accessPayload ? Math.max(accessPayload.exp - nowSeconds, 0) : 60 * 30,
    });

    cookieStore.set(REFRESH_TOKEN_COOKIE, refreshToken, {
        ...baseCookieOptions,
        maxAge: refreshPayload ? Math.max(refreshPayload.exp - nowSeconds, 0) : 60 * 60 * 24 * 7,
    });
}

export function clearAuthCookies() {
    const cookieStore = cookies();
    cookieStore.delete(ACCESS_TOKEN_COOKIE);
    cookieStore.delete(REFRESH_TOKEN_COOKIE);
}

export function readRefreshToken(): string | null {
    return cookies().get(REFRESH_TOKEN_COOKIE)?.value ?? null;
}

/**
 * Goi backend /api/auth/refresh de xoay vong cap token moi va cap nhat cookie.
 * Tra ve accessToken moi neu thanh cong, hoac null (dong thoi xoa cookie cu) neu that bai.
 */
export async function refreshAccessToken(): Promise<string | null> {
    const refreshToken = readRefreshToken();
    if (!refreshToken) {
        return null;
    }

    const payload = decodeJwtPayload(refreshToken);
    if (!payload || payload.type !== "REFRESH" || isExpired(payload)) {
        clearAuthCookies();
        return null;
    }

    try {
        const res = await fetch(`${API_BASE_URL}/api/auth/refresh`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ refreshToken }),
            cache: "no-store",
        });
        if (!res.ok) {
            clearAuthCookies();
            return null;
        }
        const data: AuthResponse = await res.json();
        setAuthCookies(data.accessToken, data.refreshToken);
        return data.accessToken;
    } catch {
        return null;
    }
}

/**
 * Lay access token hop le cho Route Handler: neu access token da het han nhung
 * van con refresh token hop le, tu dong lam moi phien (khong da user ra /login).
 */
export async function ensureAccessToken(): Promise<string | null> {
    const current = cookies().get(ACCESS_TOKEN_COOKIE)?.value;
    if (current) {
        const payload = decodeJwtPayload(current);
        if (payload && payload.type === "ACCESS" && !isExpired(payload)) {
            return current;
        }
    }
    return refreshAccessToken();
}

/**
 * Thuc thi mot API call co Bearer token va tu dong thu refresh token 1 lan neu
 * backend tra ve 401 (vi du do lech dong ho vai giay giua Next.js va Spring Boot).
 */
export async function withAccessTokenRetry<T>(
    executor: (accessToken: string) => Promise<T>
): Promise<{ ok: true; data: T } | { ok: false }> {
    const token = await ensureAccessToken();
    if (!token) {
        return { ok: false };
    }
    try {
        return { ok: true, data: await executor(token) };
    } catch (err) {
        if (err instanceof ApiError && err.status === 401) {
            const refreshed = await refreshAccessToken();
            if (!refreshed) {
                return { ok: false };
            }
            return { ok: true, data: await executor(refreshed) };
        }
        throw err;
    }
}
