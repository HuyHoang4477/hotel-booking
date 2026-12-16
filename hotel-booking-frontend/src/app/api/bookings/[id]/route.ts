import { NextRequest, NextResponse } from "next/server";
import { bookingApi, paymentApi } from "@/lib/api/endpoints";
import { withAccessTokenRetry } from "@/lib/auth/cookies";
import { checkSameOrigin, errorResponse } from "@/lib/api/route-helpers";

function parsePositiveId(raw: string): number | null {
    const num = Number(raw);
    return Number.isSafeInteger(num) && num > 0 ? num : null;
}

export async function GET(_request: NextRequest, { params }: { params: { id: string } }) {
    const bookingId = parsePositiveId(params.id);
    if (!bookingId) {
        return NextResponse.json({ message: "Mã đặt phòng không hợp lệ" }, { status: 400 });
    }

    try {
        const result = await withAccessTokenRetry((token) => bookingApi.get(bookingId, token));
        if (!result.ok) {
            return NextResponse.json({ message: "Vui lòng đăng nhập" }, { status: 401 });
        }

        return NextResponse.json(result.data);
    } catch (err) {
        return errorResponse(err);
    }
}

export async function POST(request: NextRequest, { params }: { params: { id: string } }) {
    const csrfError = checkSameOrigin(request);
    if (csrfError) return csrfError;

    const bookingId = parsePositiveId(params.id);
    if (!bookingId) {
        return NextResponse.json({ message: "Mã đặt phòng không hợp lệ" }, { status: 400 });
    }

    try {
        const body = await request.json();

        if (body.action === "cancel") {
            const result = await withAccessTokenRetry((token) => bookingApi.cancel(bookingId, token));
            if (!result.ok) {
                return NextResponse.json({ message: "Vui lòng đăng nhập" }, { status: 401 });
            }
            return NextResponse.json(result.data);
        }

        if (body.action === "pay") {
            const result = await withAccessTokenRetry((token) => paymentApi.create(bookingId, token));
            if (!result.ok) {
                return NextResponse.json({ message: "Vui lòng đăng nhập" }, { status: 401 });
            }
            return NextResponse.json(result.data, { status: 201 });
        }

        return NextResponse.json({ message: "Action không hợp lệ" }, { status: 400 });
    } catch (err) {
        return errorResponse(err);
    }
}
