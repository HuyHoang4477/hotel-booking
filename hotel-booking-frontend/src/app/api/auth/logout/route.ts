import { NextRequest, NextResponse } from "next/server";
import { clearAuthCookies } from "@/lib/auth/cookies";
import { checkSameOrigin } from "@/lib/api/route-helpers";

export async function POST(request: NextRequest) {
    const csrfError = checkSameOrigin(request);
    if (csrfError) return csrfError;

    clearAuthCookies();
    return NextResponse.json({ message: "Dang xuat thanh cong" });
}
