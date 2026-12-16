"use client";

import { useEffect, useState } from "react";
import { useAuth } from "@/lib/auth/AuthContext";
import { bookingApi, hotelApi, roomTypeApi } from "@/lib/api/endpoints";
import type { HotelResponse, RoomTypeResponse, WalkInBookingRequest } from "@/lib/api/types";
import { useToast } from "@/components/Toast";

function formatLocalDate(d: Date) {
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
}

export default function StaffWalkInPage() {
    const { user, loading: authLoading } = useAuth();
    const { toast } = useToast();
    const [hotels, setHotels] = useState<HotelResponse[]>([]);
    const [selectedHotelId, setSelectedHotelId] = useState<number | undefined>();
    const [roomTypes, setRoomTypes] = useState<RoomTypeResponse[]>([]);
    const [loading, setLoading] = useState(true);
    const [submitting, setSubmitting] = useState(false);
    const [resultMessage, setResultMessage] = useState<{ ok: boolean; text: string } | null>(null);

    const [form, setForm] = useState(() => {
        const now = new Date();
        return {
            roomTypeId: 0,
            checkIn: formatLocalDate(now),
            checkOut: formatLocalDate(new Date(now.getFullYear(), now.getMonth(), now.getDate() + 1)),
            guestCount: 1,
            guestUserId: 0,
        };
    });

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

    useEffect(() => {
        if (!activeHotelId) return;
        setLoading(true);
        roomTypeApi.list(activeHotelId)
            .then((data) => {
                setRoomTypes(data);
                const firstActive = data.find((rt) => rt.active && rt.hotelActive !== false) ?? data[0];
                setForm((f) => ({ ...f, roomTypeId: firstActive?.id ?? 0 }));
            })
            .catch(() => toast("error", "Không thể tải danh sách loại phòng"))
            .finally(() => setLoading(false));
    }, [activeHotelId, toast]);

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setSubmitting(true);
        setResultMessage(null);
        try {
            const result = await bookingApi.walkIn(form as WalkInBookingRequest, token);
            const text = `Walk-in thành công! Mã booking: ${result.code}`;
            setResultMessage({ ok: true, text });
            toast("success", text);
        } catch (err) {
            const text = err instanceof Error ? err.message : "Lỗi khi tạo walk-in booking";
            setResultMessage({ ok: false, text });
            toast("error", text);
        } finally {
            setSubmitting(false);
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

    if (authLoading || loading) return <div className="h-64 skeleton rounded-lg" />;

    return (
        <div className="space-y-6">
            <div className="flex flex-wrap items-center justify-between gap-4">
                <div>
                    <h1 className="text-2xl font-bold text-navy-900">Walk-in Booking</h1>
                    <p className="mt-1 text-sm text-gray-500">Tạo booking tại quầy cho khách đến trực tiếp</p>
                </div>
                {user?.role === "ROLE_ADMIN" && hotels.length > 0 && (
                    <select className="input !w-auto" value={selectedHotelId ?? ""} onChange={(e) => setSelectedHotelId(Number(e.target.value))}>
                        {hotels.map((h) => <option key={h.id} value={h.id}>{h.name}</option>)}
                    </select>
                )}
            </div>

            <div className="card-static max-w-lg p-6">
                <form onSubmit={handleSubmit} className="space-y-4">
                    <div>
                        <label className="label">Loại phòng *</label>
                        <select className="input" value={form.roomTypeId} onChange={(e) => setForm({ ...form, roomTypeId: Number(e.target.value) })} required>
                            {roomTypes.map(rt => {
                                const unavailable = !rt.active || rt.hotelActive === false;
                                return (
                                    <option key={rt.id} value={rt.id} disabled={unavailable}>
                                        {rt.name} — {formatVND(rt.basePricePerNight)}/đêm{unavailable ? " (Hết phòng)" : ""}
                                    </option>
                                );
                            })}
                        </select>
                    </div>

                    <div className="grid grid-cols-2 gap-3">
                        <div>
                            <label className="label">Check-in *</label>
                            <input type="date" className="input" value={form.checkIn} onChange={(e) => setForm({ ...form, checkIn: e.target.value })} required />
                        </div>
                        <div>
                            <label className="label">Check-out *</label>
                            <input type="date" className="input" value={form.checkOut} onChange={(e) => setForm({ ...form, checkOut: e.target.value })} required />
                        </div>
                    </div>

                    <div className="grid grid-cols-2 gap-3">
                        <div>
                            <label className="label">Số khách *</label>
                            <input type="number" className="input" min={1} max={20} value={form.guestCount} onChange={(e) => setForm({ ...form, guestCount: Number(e.target.value) })} required />
                        </div>
                        <div>
                            <label className="label">Guest User ID *</label>
                            <input type="number" className="input" min={1} value={form.guestUserId || ""} onChange={(e) => setForm({ ...form, guestUserId: Number(e.target.value) })} required placeholder="ID tài khoản khách" />
                        </div>
                    </div>

                    {resultMessage && (
                        <div className={`rounded-lg p-3 text-sm ${resultMessage.ok ? "bg-emerald-50 text-emerald-700" : "bg-red-50 text-red-700"}`}>
                            {resultMessage.text}
                        </div>
                    )}

                    <button type="submit" disabled={submitting} className="btn-primary w-full">
                        {submitting ? "Đang xử lý..." : "🚶 Tạo Walk-in Booking"}
                    </button>
                </form>
            </div>
        </div>
    );
}
