import { NextRequest, NextResponse } from "next/server";
import { API_BASE_URL } from "@/lib/api/client";
import { checkSameOrigin } from "@/lib/api/route-helpers";
import { ensureAccessToken, refreshAccessToken } from "@/lib/auth/cookies";

async function proxy(request: NextRequest, { params }: { params: { path: string[] } }) {
    const csrfError = checkSameOrigin(request);
    if (csrfError) return csrfError;

    const targetUrl = `${API_BASE_URL}/api/${params.path.map(encodeURIComponent).join("/")}${request.nextUrl.search}`;
    const bodyText = ["GET", "HEAD"].includes(request.method) ? undefined : await request.text();

    const forward = async (token: string | null) => {
        const headers = new Headers({ "Content-Type": "application/json" });
        if (token) headers.set("Authorization", `Bearer ${token}`);
        return fetch(targetUrl, {
            method: request.method,
            headers,
            cache: "no-store",
            redirect: "manual",
            body: bodyText,
        });
    };

    try {
        let token = await ensureAccessToken();
        let upstream = await forward(token);

        // Neu backend tu choi 401 (access token vua het han) -> thu refresh 1 lan roi goi lai
        if (upstream.status === 401 && token) {
            const refreshed = await refreshAccessToken();
            if (refreshed) {
                token = refreshed;
                upstream = await forward(token);
            }
        }

        return new NextResponse(upstream.status === 204 ? null : await upstream.text(), {
            status: upstream.status,
            headers: {
                "Content-Type": upstream.headers.get("content-type") || "application/json",
                "Cache-Control": "no-store",
            },
        });
    } catch {
        return NextResponse.json({ message: "Không thể kết nối backend" }, { status: 502 });
    }
}

export { proxy as GET, proxy as POST, proxy as PUT, proxy as PATCH, proxy as DELETE };
