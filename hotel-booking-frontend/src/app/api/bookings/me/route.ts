import { NextRequest, NextResponse } from "next/server";
import { bookingApi } from "@/lib/api/endpoints";
import { getAccessToken } from "@/lib/auth/session";
import { errorResponse } from "@/lib/api/route-helpers";

export const dynamic = "force-dynamic";

export async function GET(request: NextRequest) {
    try {
        const accessToken = getAccessToken();
        if (!accessToken) {
            return NextResponse.json({ message: "Vui lòng đăng nhập" }, { status: 401 });
        }

        const data = await bookingApi.myBookings(accessToken);
        return NextResponse.json(data);
    } catch (err) {
        return errorResponse(err);
    }
}
