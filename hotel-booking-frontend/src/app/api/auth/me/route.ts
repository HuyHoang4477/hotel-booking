import { NextResponse } from "next/server";
import { getAccessToken } from "@/lib/auth/session";
import { apiFetch } from "@/lib/api/client";

export async function GET() {
    const accessToken = getAccessToken();
    if (!accessToken) return NextResponse.json(null);
    try {
        return NextResponse.json(await apiFetch("/api/auth/me", { accessToken }));
    } catch {
        return NextResponse.json(null);
    }
}
