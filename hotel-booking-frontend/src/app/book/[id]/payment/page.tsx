"use client";

import { useEffect, useState } from "react";
import { bookingApi, paymentApi } from "@/lib/api/endpoints";
import type { BookingResponse } from "@/lib/api/types";

export default function PaymentPage({ params }: { params: { id: string } }) {
    const id = Number(params.id);
    const [booking, setBooking] = useState<BookingResponse | null>(null);
    const [error, setError] = useState("");
    const [busy, setBusy] = useState(false);
    const [now, setNow] = useState(Date.now());
    useEffect(() => {
        if (!Number.isSafeInteger(id) || id <= 0) { setError("Mã đặt phòng không hợp lệ"); return; }
        let active = true;
        const load = async () => {
            try { const data = await bookingApi.get(id, ""); if (active) { setBooking(data); setError(""); } }
            catch (e) { if (active) setError(e instanceof Error ? e.message : "Không thể tải booking"); }
        };
        void load();
        const poll = setInterval(load, 5000);
        const clock = setInterval(() => setNow(Date.now()), 1000);
        return () => { active = false; clearInterval(poll); clearInterval(clock); };
    }, [id]);
    const expired = !!booking?.holdExpiresAt && Date.parse(booking.holdExpiresAt) <= now;
    const pay = async () => {
        setBusy(true); setError("");
        try {
            const payment = await paymentApi.create(id, "");
            const url = new URL(payment.paymentUrl);
            if (url.protocol !== "https:" || !["sandbox.vnpayment.vn", "pay.vnpay.vn"].includes(url.hostname)) throw new Error("Địa chỉ thanh toán không hợp lệ");
            window.location.assign(url.href);
        } catch (e) { setError(e instanceof Error ? e.message : "Không thể tạo thanh toán"); }
        finally { setBusy(false); }
    };
    return <main className="page-container py-12"><div className="card-static mx-auto max-w-xl p-6">
        <h1 className="text-2xl font-bold">Thanh toán đặt phòng</h1>
        {error && <p role="alert" className="my-4 text-red-600">{error}</p>}
        {!booking && !error && <p>Đang tải…</p>}
        {booking && <div className="mt-4 space-y-4">
            <p>Mã đặt phòng: {booking.code}</p><p>{booking.hotelName} — {booking.roomTypeName}</p>
            <p>{new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(booking.totalPrice)}</p>
            <p>Trạng thái: {booking.status}</p>
            {expired && booking.status === "PENDING_PAYMENT" && <p>Đã hết thời gian giữ phòng. Vui lòng đặt lại.</p>}
            <button className="btn-primary" disabled={busy || expired || booking.status !== "PENDING_PAYMENT"} onClick={pay}>
                {busy ? "Đang xử lý…" : "Thanh toán qua VNPay"}
            </button>
            <p className="text-sm text-gray-500">Trạng thái được cập nhật từ máy chủ sau khi VNPay xác nhận. Bạn có thể quay lại trang này để kiểm tra.</p>
        </div>}
    </div></main>;
}
