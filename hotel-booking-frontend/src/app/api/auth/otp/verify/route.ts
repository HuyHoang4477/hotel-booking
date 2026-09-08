import { NextRequest, NextResponse } from "next/server";
import { authApi } from "@/lib/api/endpoints";
import { errorResponse } from "@/lib/api/route-helpers";

export async function POST(request: NextRequest) {
    try {
        const body = await request.json();
        const data = await authApi.verifyOtp(body);
        return NextResponse.json(data);
    } catch (err) {
        return errorResponse(err);
    }
}
