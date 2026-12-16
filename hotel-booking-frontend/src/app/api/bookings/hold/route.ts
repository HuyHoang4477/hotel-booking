import { NextRequest, NextResponse } from "next/server";
import { bookingApi } from "@/lib/api/endpoints";
import { withAccessTokenRetry } from "@/lib/auth/cookies";
import { checkSameOrigin, errorResponse } from "@/lib/api/route-helpers";

export async function POST(request: NextRequest) {
    const csrfError = checkSameOrigin(request);
    if (csrfError) return csrfError;

    try {
        const body = await request.json();
        const result = await withAccessTokenRetry((token) => bookingApi.hold(body, token));
        if (!result.ok) {
            return NextResponse.json({ message: "Vui lòng đăng nhập" }, { status: 401 });
        }

        return NextResponse.json(result.data, { status: 201 });
    } catch (err) {
        return errorResponse(err);
    }
}
