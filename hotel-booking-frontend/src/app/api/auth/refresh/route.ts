import { NextRequest, NextResponse } from "next/server";
import { authApi } from "@/lib/api/endpoints";
import { readRefreshToken, setAuthCookies, clearAuthCookies } from "@/lib/auth/cookies";
import { checkSameOrigin, errorResponse } from "@/lib/api/route-helpers";

export async function POST(request: NextRequest) {
    const csrfError = checkSameOrigin(request);
    if (csrfError) return csrfError;

    try {
        const refreshToken = readRefreshToken();
        if (!refreshToken) {
            clearAuthCookies();
            return NextResponse.json({ message: "Khong co refresh token" }, { status: 401 });
        }

        const data = await authApi.refresh(refreshToken);
        setAuthCookies(data.accessToken, data.refreshToken);

        return NextResponse.json({
            userId: data.userId,
            email: data.email,
            role: data.role,
            fullName: data.fullName,
            assignedHotelId: data.assignedHotelId,
        });
    } catch (err) {
        clearAuthCookies();
        return errorResponse(err);
    }
}
