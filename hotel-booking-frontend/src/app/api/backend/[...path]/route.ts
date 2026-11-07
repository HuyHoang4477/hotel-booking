import { NextRequest, NextResponse } from "next/server";
import { API_BASE_URL } from "@/lib/api/client";
import { getAccessToken } from "@/lib/auth/session";

async function proxy(request: NextRequest, { params }: { params: { path: string[] } }) {
    if (!["GET", "HEAD"].includes(request.method) && request.headers.get("origin") !== request.nextUrl.origin) {
        return NextResponse.json({ message: "Origin không hợp lệ" }, { status: 403 });
    }
    const token = getAccessToken();
    const headers = new Headers({ "Content-Type": "application/json" });
    if (token) headers.set("Authorization", `Bearer ${token}`);
    try {
        const upstream = await fetch(`${API_BASE_URL}/api/${params.path.map(encodeURIComponent).join("/")}${request.nextUrl.search}`, {
            method: request.method, headers, cache: "no-store", redirect: "manual",
            body: ["GET", "HEAD"].includes(request.method) ? undefined : await request.text(),
        });
        return new NextResponse(upstream.status === 204 ? null : await upstream.text(), {
            status: upstream.status,
            headers: { "Content-Type": upstream.headers.get("content-type") || "application/json", "Cache-Control": "no-store" },
        });
    } catch {
        return NextResponse.json({ message: "Không thể kết nối backend" }, { status: 502 });
    }
}
export { proxy as GET, proxy as POST, proxy as PUT, proxy as PATCH, proxy as DELETE };
