import { NextResponse } from "next/server";
import { bookingApi } from "@/lib/api/endpoints";
import { withAccessTokenRetry } from "@/lib/auth/cookies";
import { errorResponse } from "@/lib/api/route-helpers";

export const dynamic = "force-dynamic";

export async function GET() {
    try {
        const result = await withAccessTokenRetry((token) => bookingApi.myBookings(token));
        if (!result.ok) {
            return NextResponse.json({ message: "Vui lòng đăng nhập" }, { status: 401 });
        }

        return NextResponse.json(result.data);
    } catch (err) {
        return errorResponse(err);
    }
}
