import { NextRequest, NextResponse } from "next/server";
import { authApi } from "@/lib/api/endpoints";
import { setAuthCookies } from "@/lib/auth/cookies";
import { checkSameOrigin, errorResponse } from "@/lib/api/route-helpers";

export async function POST(request: NextRequest) {
    const csrfError = checkSameOrigin(request);
    if (csrfError) return csrfError;

    try {
        const body = await request.json();
        const data = await authApi.login(body);

        setAuthCookies(data.accessToken, data.refreshToken);

        return NextResponse.json({
            userId: data.userId,
            email: data.email,
            role: data.role,
            fullName: data.fullName,
            assignedHotelId: data.assignedHotelId,
        });
    } catch (err) {
        return errorResponse(err);
    }
}
