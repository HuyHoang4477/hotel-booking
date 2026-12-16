"use client";

import { useCallback, useEffect, useState } from "react";
import { useAuth } from "@/lib/auth/AuthContext";
import { adminBookingApi, bookingApi, hotelApi } from "@/lib/api/endpoints";
import type { BookingResponse, HotelResponse } from "@/lib/api/types";
import { useToast } from "@/components/Toast";

const STATUS_BADGE: Record<string, string> = {
    PENDING_PAYMENT: "badge-warning", CONFIRMED: "badge-success", CHECKED_IN: "badge-info",
    CHECKED_OUT: "badge-neutral", CANCELLED: "badge-danger", EXPIRED: "badge-neutral",
};
const STATUS_LABEL: Record<string, string> = {
    PENDING_PAYMENT: "Chờ thanh toán", CONFIRMED: "Đã xác nhận", CHECKED_IN: "Đã nhận phòng",
    CHECKED_OUT: "Đã trả phòng", CANCELLED: "Đã hủy", EXPIRED: "Hết hạn",
};

export default function StaffBookingsPage() {
    const { user, loading: authLoading } = useAuth();
    const { toast } = useToast();
    const [hotels, setHotels] = useState<HotelResponse[]>([]);
    const [selectedHotelId, setSelectedHotelId] = useState<number | undefined>();
    const [bookings, setBookings] = useState<BookingResponse[]>([]);
    const [loading, setLoading] = useState(true);
    const [filterStatus, setFilterStatus] = useState("");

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
            const data = await adminBookingApi.list({ hotelId: activeHotelId, status: filterStatus || undefined }, token);
            setBookings(data);
        } catch (err) {
            toast("error", err instanceof Error ? err.message : "Không thể tải danh sách booking");
        } finally {
            setLoading(false);
        }
    }, [activeHotelId, filterStatus, toast]);

    useEffect(() => {
        if (activeHotelId) void load();
    }, [activeHotelId, load]);

    const handleAction = async (id: number, action: "check-in" | "check-out" | "cancel") => {
        try {
            if (action === "check-in") await bookingApi.checkIn(id, token);
            else if (action === "check-out") await bookingApi.checkOut(id, token);
            else await bookingApi.cancel(id, token);
            toast("success", "Cập nhật trạng thái booking thành công");
            await load();
        } catch (err) {
            toast("error", err instanceof Error ? err.message : "Thao tác thất bại");
        }
    };

    const formatVND = (v: number) => new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(v);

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
                <h1 className="text-2xl font-bold text-navy-900">Booking</h1>
                <div className="flex flex-wrap gap-3">
                    {user?.role === "ROLE_ADMIN" && hotels.length > 0 && (
                        <select className="input !w-auto" value={selectedHotelId ?? ""} onChange={(e) => setSelectedHotelId(Number(e.target.value))}>
                            {hotels.map((h) => <option key={h.id} value={h.id}>{h.name}</option>)}
                        </select>
                    )}
                    <select className="input !w-auto" value={filterStatus} onChange={(e) => setFilterStatus(e.target.value)}>
                        <option value="">Tất cả trạng thái</option>
                        {Object.entries(STATUS_LABEL).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
                    </select>
                </div>
            </div>

            {authLoading || loading ? (
                <div className="space-y-3">{[...Array(5)].map((_, i) => <div key={i} className="h-16 skeleton rounded-lg" />)}</div>
            ) : (
                <div className="card-static overflow-x-auto">
                    <table className="w-full text-sm">
                        <thead className="border-b border-gray-100 bg-slate-50">
                            <tr>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">Mã</th>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">Loại phòng</th>
                                <th className="px-4 py-3 text-center font-medium text-gray-500">Check-in</th>
                                <th className="px-4 py-3 text-center font-medium text-gray-500">Check-out</th>
                                <th className="px-4 py-3 text-right font-medium text-gray-500">Tổng tiền</th>
                                <th className="px-4 py-3 text-center font-medium text-gray-500">Trạng thái</th>
                                <th className="px-4 py-3 text-right font-medium text-gray-500">Hành động</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-gray-50">
                            {bookings.map(b => (
                                <tr key={b.id} className="hover:bg-slate-50/50">
                                    <td className="px-4 py-3 font-mono text-xs font-medium text-brand-500">{b.code}</td>
                                    <td className="px-4 py-3 text-gray-900">{b.roomTypeName}</td>
                                    <td className="px-4 py-3 text-center text-gray-600">{b.checkIn}</td>
                                    <td className="px-4 py-3 text-center text-gray-600">{b.checkOut}</td>
                                    <td className="px-4 py-3 text-right font-medium">{formatVND(b.totalPrice)}</td>
                                    <td className="px-4 py-3 text-center"><span className={`badge ${STATUS_BADGE[b.status]}`}>{STATUS_LABEL[b.status]}</span></td>
                                    <td className="px-4 py-3 text-right whitespace-nowrap">
                                        {b.status === "CONFIRMED" && <button type="button" onClick={() => handleAction(b.id, "check-in")} className="btn-ghost btn-sm !text-emerald-600">Check-in</button>}
                                        {b.status === "CHECKED_IN" && <button type="button" onClick={() => handleAction(b.id, "check-out")} className="btn-ghost btn-sm !text-blue-600">Check-out</button>}
                                        {(b.status === "PENDING_PAYMENT" || b.status === "CONFIRMED") && <button type="button" onClick={() => handleAction(b.id, "cancel")} className="btn-ghost btn-sm !text-red-500">Hủy</button>}
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                    {bookings.length === 0 && <div className="py-12 text-center text-gray-400">Không có booking nào</div>}
                </div>
            )}
        </div>
    );
}
