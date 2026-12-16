import { NextRequest, NextResponse } from "next/server";
import { authApi } from "@/lib/api/endpoints";
import { checkSameOrigin, errorResponse } from "@/lib/api/route-helpers";

export async function POST(request: NextRequest) {
    const csrfError = checkSameOrigin(request);
    if (csrfError) return csrfError;

    try {
        const body = await request.json();
        const data = await authApi.register(body);
        return NextResponse.json(data, { status: 201 });
    } catch (err) {
        return errorResponse(err);
    }
}
