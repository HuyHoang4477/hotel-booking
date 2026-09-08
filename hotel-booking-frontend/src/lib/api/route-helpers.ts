import { NextResponse } from "next/server";
import { ApiError } from "@/lib/api/client";

/** Dung trong moi Route Handler duoi app/api/**, bien loi tu backend thanh JSON response dung status. */
export function errorResponse(err: unknown) {
    if (err instanceof ApiError) {
        return NextResponse.json(
            { message: err.message, fieldErrors: err.fieldErrors },
            { status: err.status }
        );
    }
    console.error("Loi khong mong doi trong Route Handler:", err);
    return NextResponse.json({ message: "Da xay ra loi he thong" }, { status: 500 });
}