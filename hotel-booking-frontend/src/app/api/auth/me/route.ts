import { NextResponse } from "next/server";
import { ensureAccessToken, refreshAccessToken } from "@/lib/auth/cookies";
import { apiFetch, ApiError } from "@/lib/api/client";

export const dynamic = "force-dynamic";

export async function GET() {
    let accessToken = await ensureAccessToken();
    if (!accessToken) return NextResponse.json(null);
    try {
        return NextResponse.json(await apiFetch("/api/auth/me", { accessToken }));
    } catch (err) {
        if (err instanceof ApiError && err.status === 401) {
            accessToken = await refreshAccessToken();
            if (accessToken) {
                try {
                    return NextResponse.json(await apiFetch("/api/auth/me", { accessToken }));
                } catch {
                    return NextResponse.json(null);
                }
            }
        }
        return NextResponse.json(null);
    }
}
