"use client";

import { useEffect, useState } from "react";
import { adminBookingApi, bookingApi, hotelApi } from "@/lib/api/endpoints";
import type { BookingResponse, HotelResponse } from "@/lib/api/types";
import { useToast } from "@/components/Toast";

const STATUS_BADGE: Record<string, string> = {
    PENDING_PAYMENT: "badge-warning",
    CONFIRMED: "badge-success",
    CHECKED_IN: "badge-info",
    CHECKED_OUT: "badge-neutral",
    CANCELLED: "badge-danger",
    EXPIRED: "badge-neutral",
};

const STATUS_LABEL: Record<string, string> = {
    PENDING_PAYMENT: "Chờ thanh toán",
    CONFIRMED: "Đã xác nhận",
    CHECKED_IN: "Đã nhận phòng",
    CHECKED_OUT: "Đã trả phòng",
    CANCELLED: "Đã hủy",
    EXPIRED: "Hết hạn",
};

export default function AdminBookingsPage() {
    const { toast } = useToast();
    const [bookings, setBookings] = useState<BookingResponse[]>([]);
    const [hotels, setHotels] = useState<HotelResponse[]>([]);
    const [loading, setLoading] = useState(true);
    const [filterHotelId, setFilterHotelId] = useState<number | undefined>();
    const [filterStatus, setFilterStatus] = useState("");

    const token = ""; // HttpOnly session is attached by the Next.js API proxy.

    const load = async () => {
        setLoading(true);
        try {
            const [bData, hData] = await Promise.all([
                adminBookingApi.list({ hotelId: filterHotelId, status: filterStatus || undefined }, token),
                hotelApi.list(),
            ]);
            setBookings(bData); setHotels(hData);
        } catch (err) {
            toast("error", err instanceof Error ? err.message : "Không thể tải danh sách đặt phòng");
        } finally { setLoading(false); }
    };
    useEffect(() => { void load(); }, [filterHotelId, filterStatus]); // eslint-disable-line react-hooks/exhaustive-deps

    const handleAction = async (bookingId: number, action: "cancel" | "check-in" | "check-out") => {
        try {
            if (action === "cancel") await bookingApi.cancel(bookingId, token);
            else if (action === "check-in") await bookingApi.checkIn(bookingId, token);
            else if (action === "check-out") await bookingApi.checkOut(bookingId, token);
            toast("success", "Thao tác thành công");
            await load();
        } catch (err) {
            toast("error", err instanceof Error ? err.message : "Thao tác thất bại");
        }
    };

    const formatVND = (v: number) => new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(v);

    return (
        <div className="space-y-6">
            <div>
                <h1 className="text-2xl font-bold text-navy-900">Quản lý Đặt phòng</h1>
                <p className="mt-1 text-sm text-gray-500">{bookings.length} booking</p>
            </div>

            <div className="flex flex-wrap gap-3">
                <select className="input !w-auto" value={filterHotelId ?? ""} onChange={(e) => setFilterHotelId(e.target.value ? Number(e.target.value) : undefined)}>
                    <option value="">Tất cả khách sạn</option>
                    {hotels.map(h => <option key={h.id} value={h.id}>{h.name}</option>)}
                </select>
                <select className="input !w-auto" value={filterStatus} onChange={(e) => setFilterStatus(e.target.value)}>
                    <option value="">Tất cả trạng thái</option>
                    {Object.entries(STATUS_LABEL).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
                </select>
            </div>

            {loading ? (
                <div className="space-y-3">{[...Array(5)].map((_, i) => <div key={i} className="h-16 skeleton rounded-lg" />)}</div>
            ) : (
                <div className="card-static overflow-x-auto">
                    <table className="w-full text-sm">
                        <thead className="border-b border-gray-100 bg-slate-50">
                            <tr>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">Mã</th>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">Khách sạn</th>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">Loại phòng</th>
                                <th className="px-4 py-3 text-center font-medium text-gray-500">Check-in</th>
                                <th className="px-4 py-3 text-center font-medium text-gray-500">Check-out</th>
                                <th className="px-4 py-3 text-center font-medium text-gray-500">Khách</th>
                                <th className="px-4 py-3 text-right font-medium text-gray-500">Tổng tiền</th>
                                <th className="px-4 py-3 text-center font-medium text-gray-500">Trạng thái</th>
                                <th className="px-4 py-3 text-right font-medium text-gray-500">Hành động</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-gray-50">
                            {bookings.map((b) => (
                                <tr key={b.id} className="transition-colors hover:bg-slate-50/50">
                                    <td className="px-4 py-3 font-mono text-xs font-medium text-brand-500">{b.code}</td>
                                    <td className="px-4 py-3 text-gray-600">{b.hotelName}</td>
                                    <td className="px-4 py-3 text-gray-900">{b.roomTypeName}</td>
                                    <td className="px-4 py-3 text-center text-gray-600">{b.checkIn}</td>
                                    <td className="px-4 py-3 text-center text-gray-600">{b.checkOut}</td>
                                    <td className="px-4 py-3 text-center">{b.guestCount}</td>
                                    <td className="px-4 py-3 text-right font-medium">{formatVND(b.totalPrice)}</td>
                                    <td className="px-4 py-3 text-center">
                                        <span className={`badge ${STATUS_BADGE[b.status]}`}>{STATUS_LABEL[b.status]}</span>
                                    </td>
                                    <td className="px-4 py-3 text-right whitespace-nowrap">
                                        {b.status === "CONFIRMED" && (
                                            <button onClick={() => handleAction(b.id, "check-in")} className="btn-ghost btn-sm !text-emerald-600">Check-in</button>
                                        )}
                                        {b.status === "CHECKED_IN" && (
                                            <button onClick={() => handleAction(b.id, "check-out")} className="btn-ghost btn-sm !text-blue-600">Check-out</button>
                                        )}
                                        {(b.status === "PENDING_PAYMENT" || b.status === "CONFIRMED") && (
                                            <button onClick={() => handleAction(b.id, "cancel")} className="btn-ghost btn-sm !text-red-500">Hủy</button>
                                        )}
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                    {bookings.length === 0 && (
                        <div className="py-12 text-center text-gray-400">Không có booking nào</div>
                    )}
                </div>
            )}
        </div>
    );
}
