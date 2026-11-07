"use client";

import { useEffect, useState } from "react";
import { useAuth } from "@/lib/auth/AuthContext";
import { adminBookingApi, bookingApi } from "@/lib/api/endpoints";
import type { BookingResponse } from "@/lib/api/types";

export default function StaffCheckinPage() {
    const { user } = useAuth();
    const [bookings, setBookings] = useState<BookingResponse[]>([]);
    const [loading, setLoading] = useState(true);
    const [tab, setTab] = useState<"checkin" | "checkout">("checkin");

    const token = ""; // HttpOnly session is attached by the Next.js API proxy.

    const load = async () => {
        setLoading(true);
        try {
            const status = tab === "checkin" ? "CONFIRMED" : "CHECKED_IN";
            const data = await adminBookingApi.list({ hotelId: user?.assignedHotelId, status }, token);
            setBookings(data);
        } finally { setLoading(false); }
    };
    useEffect(() => { if (user?.assignedHotelId) load(); }, [user, tab]);

    const handleAction = async (id: number) => {
        try {
            if (tab === "checkin") await bookingApi.checkIn(id, token);
            else await bookingApi.checkOut(id, token);
            await load();
        } catch (err) { console.error(err); }
    };

    return (
        <div className="space-y-6">
            <h1 className="text-2xl font-bold text-navy-900">Check-in / Check-out</h1>

            <div className="flex gap-2">
                <button onClick={() => setTab("checkin")} className={`btn ${tab === "checkin" ? "btn-primary" : "btn-secondary"}`}>
                    🔑 Check-in ({tab === "checkin" ? bookings.length : "..."})
                </button>
                <button onClick={() => setTab("checkout")} className={`btn ${tab === "checkout" ? "btn-primary" : "btn-secondary"}`}>
                    🚪 Check-out ({tab === "checkout" ? bookings.length : "..."})
                </button>
            </div>

            {loading ? (
                <div className="space-y-3">{[...Array(3)].map((_, i) => <div key={i} className="h-24 skeleton rounded-lg" />)}</div>
            ) : bookings.length === 0 ? (
                <div className="card-static p-12 text-center text-gray-400">
                    {tab === "checkin" ? "Không có booking nào chờ check-in" : "Không có khách nào đang ở"}
                </div>
            ) : (
                <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
                    {bookings.map(b => (
                        <div key={b.id} className="card-static p-5">
                            <div className="flex items-center justify-between mb-3">
                                <span className="font-mono text-sm font-bold text-brand-500">{b.code}</span>
                                <span className={`badge ${tab === "checkin" ? "badge-success" : "badge-info"}`}>
                                    {tab === "checkin" ? "Chờ check-in" : "Đang ở"}
                                </span>
                            </div>
                            <p className="text-sm font-medium text-gray-900">{b.roomTypeName}</p>
                            <p className="text-xs text-gray-500 mt-1">{b.checkIn} → {b.checkOut} · {b.guestCount} khách</p>
                            <p className="text-sm font-semibold text-navy-900 mt-2">
                                {new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(b.totalPrice)}
                            </p>
                            <button onClick={() => handleAction(b.id)}
                                className={`mt-4 w-full ${tab === "checkin" ? "btn-primary" : "btn-secondary"}`}>
                                {tab === "checkin" ? "✅ Xác nhận Check-in" : "🔓 Xác nhận Check-out"}
                            </button>
                        </div>
                    ))}
                </div>
            )}
        </div>
    );
}
