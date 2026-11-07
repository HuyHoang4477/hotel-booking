"use client";

import { useEffect, useState } from "react";
import { useAuth } from "@/lib/auth/AuthContext";
import { bookingApi, roomTypeApi } from "@/lib/api/endpoints";
import type { RoomTypeResponse, WalkInBookingRequest } from "@/lib/api/types";

export default function StaffWalkInPage() {
    const { user } = useAuth();
    const [roomTypes, setRoomTypes] = useState<RoomTypeResponse[]>([]);
    const [loading, setLoading] = useState(true);
    const [submitting, setSubmitting] = useState(false);
    const [success, setSuccess] = useState("");

    const [form, setForm] = useState({
        roomTypeId: 0,
        checkIn: new Date().toISOString().slice(0, 10),
        checkOut: new Date(Date.now() + 86400000).toISOString().slice(0, 10),
        guestCount: 1,
        guestUserId: 0,
    });

    const token = ""; // HttpOnly session is attached by the Next.js API proxy.

    useEffect(() => {
        if (user?.assignedHotelId) {
            roomTypeApi.list(user.assignedHotelId).then((data) => {
                setRoomTypes(data);
                if (data.length > 0) setForm(f => ({ ...f, roomTypeId: data[0].id }));
            }).finally(() => setLoading(false));
        }
    }, [user]);

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setSubmitting(true); setSuccess("");
        try {
            const result = await bookingApi.walkIn(form as WalkInBookingRequest, token);
            setSuccess(`Walk-in thành công! Mã booking: ${result.code}`);
        } catch (err) {
            console.error(err);
            setSuccess("Lỗi khi tạo walk-in booking");
        } finally { setSubmitting(false); }
    };

    const formatVND = (v: number) => new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(v);

    if (loading) return <div className="h-64 skeleton rounded-lg" />;

    return (
        <div className="space-y-6">
            <div>
                <h1 className="text-2xl font-bold text-navy-900">Walk-in Booking</h1>
                <p className="mt-1 text-sm text-gray-500">Tạo booking tại quầy cho khách đến trực tiếp</p>
            </div>

            <div className="card-static max-w-lg p-6">
                <form onSubmit={handleSubmit} className="space-y-4">
                    <div>
                        <label className="label">Loại phòng *</label>
                        <select className="input" value={form.roomTypeId} onChange={(e) => setForm({...form, roomTypeId: Number(e.target.value)})} required>
                            {roomTypes.map(rt => (
                                <option key={rt.id} value={rt.id}>{rt.name} — {formatVND(rt.basePricePerNight)}/đêm</option>
                            ))}
                        </select>
                    </div>

                    <div className="grid grid-cols-2 gap-3">
                        <div>
                            <label className="label">Check-in *</label>
                            <input type="date" className="input" value={form.checkIn} onChange={(e) => setForm({...form, checkIn: e.target.value})} required />
                        </div>
                        <div>
                            <label className="label">Check-out *</label>
                            <input type="date" className="input" value={form.checkOut} onChange={(e) => setForm({...form, checkOut: e.target.value})} required />
                        </div>
                    </div>

                    <div className="grid grid-cols-2 gap-3">
                        <div>
                            <label className="label">Số khách *</label>
                            <input type="number" className="input" min={1} max={20} value={form.guestCount} onChange={(e) => setForm({...form, guestCount: Number(e.target.value)})} required />
                        </div>
                        <div>
                            <label className="label">Guest User ID *</label>
                            <input type="number" className="input" min={1} value={form.guestUserId || ""} onChange={(e) => setForm({...form, guestUserId: Number(e.target.value)})} required placeholder="ID tài khoản khách" />
                        </div>
                    </div>

                    {success && (
                        <div className={`rounded-lg p-3 text-sm ${success.includes("thành công") ? "bg-emerald-50 text-emerald-700" : "bg-red-50 text-red-700"}`}>
                            {success}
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
