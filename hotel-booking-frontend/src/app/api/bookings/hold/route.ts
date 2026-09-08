import { NextRequest, NextResponse } from "next/server";
import { bookingApi } from "@/lib/api/endpoints";
import { getAccessToken } from "@/lib/auth/session";
import { errorResponse } from "@/lib/api/route-helpers";

export async function POST(request: NextRequest) {
    try {
        const accessToken = getAccessToken();
        if (!accessToken) {
            return NextResponse.json({ message: "Vui lòng đăng nhập" }, { status: 401 });
        }

        const body = await request.json();
        const data = await bookingApi.hold(body, accessToken);
        return NextResponse.json(data, { status: 201 });
    } catch (err) {
        return errorResponse(err);
    }
}
