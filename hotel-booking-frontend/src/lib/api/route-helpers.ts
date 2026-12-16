import { NextRequest, NextResponse } from "next/server";
import { ApiError } from "@/lib/api/client";

/** Dung trong moi Route Handler duoi app/api/**, bien loi tu backend thanh JSON response dung status. */
export function errorResponse(err: unknown) {
    if (err instanceof ApiError) {
        return NextResponse.json(
            { message: err.message, fieldErrors: err.fieldErrors },
            { status: err.status }
        );
    }
    console.error("Loi khong mong doi trong Route Handler:", err);
    return NextResponse.json({ message: "Da xay ra loi he thong" }, { status: 500 });
}

/** Chong CSRF: moi request mutation (POST/PUT/PATCH/DELETE) phai co Origin khop voi origin hien tai. */
export function checkSameOrigin(request: NextRequest): NextResponse | null {
    if (["GET", "HEAD", "OPTIONS"].includes(request.method)) {
        return null;
    }
    const origin = request.headers.get("origin");
    if (origin !== request.nextUrl.origin) {
        return NextResponse.json({ message: "Origin không hợp lệ" }, { status: 403 });
    }
    return null;
}
