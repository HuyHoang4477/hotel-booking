import { NextRequest, NextResponse } from "next/server";
import { bookingApi, paymentApi } from "@/lib/api/endpoints";
import { getAccessToken } from "@/lib/auth/session";
import { errorResponse } from "@/lib/api/route-helpers";

export async function GET(request: NextRequest, { params }: { params: { id: string } }) {
    try {
        const accessToken = getAccessToken();
        if (!accessToken) {
            return NextResponse.json({ message: "Vui lòng đăng nhập" }, { status: 401 });
        }

        const data = await bookingApi.get(Number(params.id), accessToken);
        return NextResponse.json(data);
    } catch (err) {
        return errorResponse(err);
    }
}

export async function POST(request: NextRequest, { params }: { params: { id: string } }) {
    try {
        const accessToken = getAccessToken();
        if (!accessToken) {
            return NextResponse.json({ message: "Vui lòng đăng nhập" }, { status: 401 });
        }

        const body = await request.json();

        if (body.action === "cancel") {
            const data = await bookingApi.cancel(Number(params.id), accessToken);
            return NextResponse.json(data);
        }

        if (body.action === "pay") {
            const data = await paymentApi.create(Number(params.id), accessToken);
            return NextResponse.json(data, { status: 201 });
        }

        return NextResponse.json({ message: "Action không hợp lệ" }, { status: 400 });
    } catch (err) {
        return errorResponse(err);
    }
}
