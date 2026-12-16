"use client";

import { useAuth } from "@/lib/auth/AuthContext";
import { adminDashboardApi, adminBookingApi, hotelApi } from "@/lib/api/endpoints";
import { useEffect, useState } from "react";
import type { DashboardTimelineResponse, BookingResponse, HotelResponse } from "@/lib/api/types";
import { useToast } from "@/components/Toast";

function formatLocalDate(d: Date) {
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
}

function formatDayMonth(isoDate: string) {
    const [, m, d] = isoDate.split("-").map(Number);
    if (!m || !d) return isoDate;
    return `${d}/${m}`;
}

export default function StaffDashboardPage() {
    const { user, loading: authLoading } = useAuth();
    const { toast } = useToast();
    const [hotels, setHotels] = useState<HotelResponse[]>([]);
    const [selectedHotelId, setSelectedHotelId] = useState<number | undefined>();
    const [timeline, setTimeline] = useState<DashboardTimelineResponse | null>(null);
    const [recentBookings, setRecentBookings] = useState<BookingResponse[]>([]);
    const [loading, setLoading] = useState(true);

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

    useEffect(() => {
        if (!activeHotelId) return;
        const load = async () => {
            setLoading(true);
            const token = "";
            const now = new Date();
            const today = formatLocalDate(now);
            const future = formatLocalDate(new Date(now.getFullYear(), now.getMonth(), now.getDate() + 14));

            try {
                const [tl, bk] = await Promise.all([
                    adminDashboardApi.timeline({ hotelId: activeHotelId, from: today, to: future }, token),
                    adminBookingApi.list({ hotelId: activeHotelId }, token),
                ]);
                setTimeline(tl);
                setRecentBookings(bk.slice(0, 10));
            } catch (err) {
                toast("error", err instanceof Error ? err.message : "Không thể tải dữ liệu bảng điều khiển");
            } finally {
                setLoading(false);
            }
        };
        void load();
    }, [activeHotelId, toast]);

    if (!authLoading && !activeHotelId && user?.role !== "ROLE_ADMIN") {
        return (
            <div className="flex items-center justify-center min-h-[400px]">
                <div className="card-static p-8 text-center">
                    <p className="text-4xl mb-4">⚠️</p>
                    <h2 className="text-lg font-semibold text-gray-900">Chưa được gán khách sạn</h2>
                    <p className="mt-2 text-sm text-gray-500">Vui lòng liên hệ Admin để được gán khách sạn phụ trách.</p>
                </div>
            </div>
        );
    }

    if (authLoading || loading) {
        return <div className="space-y-4">{[...Array(4)].map((_, i) => <div key={i} className="h-20 skeleton rounded-lg" />)}</div>;
    }

    const STATUS_LABEL: Record<string, string> = {
        PENDING_PAYMENT: "Chờ TT", CONFIRMED: "Xác nhận", CHECKED_IN: "Đã nhận", CHECKED_OUT: "Đã trả", CANCELLED: "Hủy", EXPIRED: "Hết hạn",
    };
    const STATUS_BADGE: Record<string, string> = {
        PENDING_PAYMENT: "badge-warning", CONFIRMED: "badge-success", CHECKED_IN: "badge-info", CHECKED_OUT: "badge-neutral", CANCELLED: "badge-danger", EXPIRED: "badge-neutral",
    };

    return (
        <div className="space-y-8">
            <div className="flex flex-wrap items-center justify-between gap-4">
                <div>
                    <h1 className="text-2xl font-bold text-navy-900">Staff Dashboard</h1>
                    <p className="mt-1 text-sm text-gray-500">{timeline?.hotelName} — 14 ngày tới</p>
                </div>
                {user?.role === "ROLE_ADMIN" && hotels.length > 0 && (
                    <select
                        className="input !w-auto"
                        value={selectedHotelId ?? ""}
                        onChange={(e) => setSelectedHotelId(Number(e.target.value))}
                    >
                        {hotels.map((h) => <option key={h.id} value={h.id}>{h.name}</option>)}
                    </select>
                )}
            </div>

            {/* Timeline */}
            {timeline && timeline.roomTypes.length > 0 && (
                <div className="card-static overflow-x-auto p-4">
                    <h2 className="mb-4 text-lg font-semibold">Tình trạng phòng</h2>
                    {timeline.roomTypes.map(rt => (
                        <div key={rt.roomTypeId} className="mb-4">
                            <p className="text-sm font-medium text-gray-700 mb-2">{rt.roomTypeName}</p>
                            <div className="flex gap-1">
                                {rt.days.map(day => {
                                    const pct = day.totalRooms > 0 ? (day.bookedRooms / day.totalRooms) * 100 : 0;
                                    return (
                                        <div key={day.date} className="flex flex-col items-center" title={`${day.date}: ${day.availableRooms}/${day.totalRooms} trống`}>
                                            <div className={`h-8 w-8 rounded text-[9px] font-bold flex items-center justify-center ${
                                                pct >= 100 ? "bg-red-500 text-white" : pct >= 70 ? "bg-amber-400 text-white" : "bg-emerald-100 text-emerald-700"
                                            }`}>
                                                {day.availableRooms}
                                            </div>
                                            <span className="text-[9px] text-gray-400 mt-0.5">{formatDayMonth(day.date)}</span>
                                        </div>
                                    );
                                })}
                            </div>
                        </div>
                    ))}
                </div>
            )}

            {/* Recent bookings */}
            <div className="card-static overflow-hidden">
                <div className="border-b border-gray-100 px-4 py-3 bg-slate-50">
                    <h2 className="text-sm font-semibold text-gray-700">Booking gần đây</h2>
                </div>
                <table className="w-full text-sm">
                    <tbody className="divide-y divide-gray-50">
                        {recentBookings.map(b => (
                            <tr key={b.id} className="hover:bg-slate-50/50">
                                <td className="px-4 py-2 font-mono text-xs text-brand-500">{b.code}</td>
                                <td className="px-4 py-2 text-gray-600">{b.roomTypeName}</td>
                                <td className="px-4 py-2 text-gray-500 text-xs">{b.checkIn} → {b.checkOut}</td>
                                <td className="px-4 py-2"><span className={`badge ${STATUS_BADGE[b.status]}`}>{STATUS_LABEL[b.status]}</span></td>
                            </tr>
                        ))}
                    </tbody>
                </table>
                {recentBookings.length === 0 && <div className="py-8 text-center text-gray-400">Không có booking</div>}
            </div>
        </div>
    );
}
