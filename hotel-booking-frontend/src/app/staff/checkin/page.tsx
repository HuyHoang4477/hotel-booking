"use client";

import { useCallback, useEffect, useState } from "react";
import { useAuth } from "@/lib/auth/AuthContext";
import { adminBookingApi, bookingApi, hotelApi } from "@/lib/api/endpoints";
import type { BookingResponse, HotelResponse } from "@/lib/api/types";
import { useToast } from "@/components/Toast";

export default function StaffCheckinPage() {
    const { user, loading: authLoading } = useAuth();
    const { toast } = useToast();
    const [hotels, setHotels] = useState<HotelResponse[]>([]);
    const [selectedHotelId, setSelectedHotelId] = useState<number | undefined>();
    const [bookings, setBookings] = useState<BookingResponse[]>([]);
    const [loading, setLoading] = useState(true);
    const [tab, setTab] = useState<"checkin" | "checkout">("checkin");

    const token = "";
    const activeHotelId = user?.assignedHotelId ?? selectedHotelId;

    useEffect(() => {
        if (authLoading || !user) return;
        if (user.assignedHotelId) {
            setSelectedHotelId(user.assignedHotelId);
            return;
        }
        if (user.role === "ROLE_ADMIN") {
            hotelApi.list().then((list) => {
                setHotels(list);
                if (list.length > 0) setSelectedHotelId(list[0].id);
                else setLoading(false);
            }).catch(() => setLoading(false));
        } else {
            setLoading(false);
        }
    }, [authLoading, user]);

    const load = useCallback(async () => {
        if (!activeHotelId) return;
        setLoading(true);
        try {
            const status = tab === "checkin" ? "CONFIRMED" : "CHECKED_IN";
            const data = await adminBookingApi.list({ hotelId: activeHotelId, status }, token);
            setBookings(data);
        } catch (err) {
            toast("error", err instanceof Error ? err.message : "Không thể tải danh sách");
        } finally {
            setLoading(false);
        }
    }, [activeHotelId, tab, toast]);

    useEffect(() => {
        if (activeHotelId) void load();
    }, [activeHotelId, load]);

    const handleAction = async (id: number) => {
        try {
            if (tab === "checkin") await bookingApi.checkIn(id, token);
            else await bookingApi.checkOut(id, token);
            toast("success", tab === "checkin" ? "Check-in thành công" : "Check-out thành công");
            await load();
        } catch (err) {
            toast("error", err instanceof Error ? err.message : "Thao tác thất bại");
        }
    };

    if (!authLoading && !activeHotelId && user?.role !== "ROLE_ADMIN") {
        return (
            <div className="card-static p-8 text-center">
                <h2 className="text-lg font-semibold text-gray-900">Chưa được gán khách sạn</h2>
                <p className="mt-2 text-sm text-gray-500">Vui lòng liên hệ Admin để được gán khách sạn phụ trách.</p>
            </div>
        );
    }

    return (
        <div className="space-y-6">
            <div className="flex flex-wrap items-center justify-between gap-4">
                <h1 className="text-2xl font-bold text-navy-900">Check-in / Check-out</h1>
                {user?.role === "ROLE_ADMIN" && hotels.length > 0 && (
                    <select className="input !w-auto" value={selectedHotelId ?? ""} onChange={(e) => setSelectedHotelId(Number(e.target.value))}>
                        {hotels.map((h) => <option key={h.id} value={h.id}>{h.name}</option>)}
                    </select>
                )}
            </div>

            <div className="flex gap-2">
                <button type="button" onClick={() => setTab("checkin")} className={`btn ${tab === "checkin" ? "btn-primary" : "btn-secondary"}`}>
                    🔑 Check-in ({tab === "checkin" ? bookings.length : "..."})
                </button>
                <button type="button" onClick={() => setTab("checkout")} className={`btn ${tab === "checkout" ? "btn-primary" : "btn-secondary"}`}>
                    🚪 Check-out ({tab === "checkout" ? bookings.length : "..."})
                </button>
            </div>

            {authLoading || loading ? (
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
                            <button type="button" onClick={() => handleAction(b.id)}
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
