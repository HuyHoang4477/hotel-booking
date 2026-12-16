"use client";

import { useEffect, useState } from "react";
import { roomApi, roomTypeApi, hotelApi } from "@/lib/api/endpoints";
import type { RoomResponse, RoomTypeResponse, HotelResponse } from "@/lib/api/types";
import { useToast } from "@/components/Toast";

const STATUS_COLORS: Record<string, string> = {
    AVAILABLE: "badge-success",
    OCCUPIED: "badge-info",
    CLEANING: "badge-warning",
    MAINTENANCE: "badge-danger",
};

const STATUS_LABELS: Record<string, string> = {
    AVAILABLE: "Trống",
    OCCUPIED: "Có khách",
    CLEANING: "Dọn phòng",
    MAINTENANCE: "Bảo trì",
};

export default function AdminRoomsPage() {
    const { toast } = useToast();
    const [rooms, setRooms] = useState<RoomResponse[]>([]);
    const [roomTypes, setRoomTypes] = useState<RoomTypeResponse[]>([]);
    const [hotels, setHotels] = useState<HotelResponse[]>([]);
    const [selectedHotelId, setSelectedHotelId] = useState<number | undefined>();
    const [selectedRoomTypeId, setSelectedRoomTypeId] = useState<number | undefined>();
    const [loading, setLoading] = useState(true);
    const [showForm, setShowForm] = useState(false);
    const [form, setForm] = useState({ roomTypeId: 0, roomNumber: "", floor: 1 });
    const [saving, setSaving] = useState(false);

    const token = ""; // HttpOnly session is attached by the Next.js API proxy.

    useEffect(() => {
        hotelApi.list()
            .then(setHotels)
            .catch((err) => toast("error", err instanceof Error ? err.message : "Không thể tải danh sách khách sạn"));
    }, [toast]);

    useEffect(() => {
        roomTypeApi.list(selectedHotelId)
            .then(setRoomTypes)
            .catch((err) => toast("error", err instanceof Error ? err.message : "Không thể tải danh sách loại phòng"));
    }, [selectedHotelId, toast]);

    useEffect(() => {
        if (selectedRoomTypeId) {
            setLoading(true);
            roomApi.listByRoomType(selectedRoomTypeId, token)
                .then(setRooms)
                .catch((err) => toast("error", err instanceof Error ? err.message : "Không thể tải danh sách phòng"))
                .finally(() => setLoading(false));
        } else {
            setRooms([]);
            setLoading(false);
        }
    }, [selectedRoomTypeId, toast]);

    const handleCreate = async (e: React.FormEvent) => {
        e.preventDefault(); setSaving(true);
        try {
            await roomApi.create({ roomTypeId: form.roomTypeId || selectedRoomTypeId!, roomNumber: form.roomNumber, floor: form.floor }, token);
            toast("success", "Đã thêm phòng mới");
            setShowForm(false);
            if (selectedRoomTypeId) {
                const data = await roomApi.listByRoomType(selectedRoomTypeId, token);
                setRooms(data);
            }
        } catch (err) {
            toast("error", err instanceof Error ? err.message : "Không thể thêm phòng");
        } finally { setSaving(false); }
    };

    const handleStatusChange = async (roomId: number, newStatus: string) => {
        try {
            await roomApi.updateStatus(roomId, { status: newStatus as RoomResponse["status"] }, token);
            toast("success", "Đã cập nhật trạng thái phòng");
            if (selectedRoomTypeId) {
                const data = await roomApi.listByRoomType(selectedRoomTypeId, token);
                setRooms(data);
            }
        } catch (err) {
            toast("error", err instanceof Error ? err.message : "Không thể đổi trạng thái phòng");
        }
    };

    return (
        <div className="space-y-6">
            <div className="flex flex-wrap items-center justify-between gap-4">
                <div>
                    <h1 className="text-2xl font-bold text-navy-900">Quản lý Phòng</h1>
                    <p className="mt-1 text-sm text-gray-500">Quản lý phòng vật lý và trạng thái</p>
                </div>
                <button
                    onClick={() => { setShowForm(true); setForm({ roomTypeId: selectedRoomTypeId ?? roomTypes[0]?.id ?? 0, roomNumber: "", floor: 1 }); }}
                    className="btn-primary"
                    disabled={roomTypes.length === 0}
                >
                    + Thêm phòng
                </button>
            </div>

            {/* Filters */}
            <div className="flex flex-wrap gap-3">
                <select className="input !w-auto" value={selectedHotelId ?? ""} onChange={(e) => { setSelectedHotelId(e.target.value ? Number(e.target.value) : undefined); setSelectedRoomTypeId(undefined); }}>
                    <option value="">Chọn khách sạn</option>
                    {hotels.map(h => <option key={h.id} value={h.id}>{h.name}</option>)}
                </select>
                <select className="input !w-auto" value={selectedRoomTypeId ?? ""} onChange={(e) => setSelectedRoomTypeId(e.target.value ? Number(e.target.value) : undefined)}>
                    <option value="">Chọn loại phòng</option>
                    {roomTypes.map(rt => <option key={rt.id} value={rt.id}>{rt.name}</option>)}
                </select>
            </div>

            {showForm && (
                <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 backdrop-blur-sm" onClick={() => setShowForm(false)}>
                    <div className="card-static w-full max-w-md p-6" onClick={(e) => e.stopPropagation()}>
                        <h2 className="mb-4 text-lg font-semibold">Thêm Phòng</h2>
                        <form onSubmit={handleCreate} className="space-y-4">
                            <div>
                                <label className="label">Loại phòng</label>
                                <select className="input" value={form.roomTypeId} onChange={(e) => setForm({...form, roomTypeId: Number(e.target.value)})}>
                                    {roomTypes.map(rt => <option key={rt.id} value={rt.id}>{rt.name} ({rt.hotelName})</option>)}
                                </select>
                            </div>
                            <div><label className="label">Số phòng *</label><input className="input" value={form.roomNumber} onChange={(e) => setForm({...form, roomNumber: e.target.value})} required /></div>
                            <div><label className="label">Tầng</label><input type="number" className="input" min={1} value={form.floor} onChange={(e) => setForm({...form, floor: Number(e.target.value)})} /></div>
                            <div className="flex gap-3 pt-2">
                                <button type="submit" disabled={saving} className="btn-primary flex-1">{saving ? "Đang lưu..." : "Thêm"}</button>
                                <button type="button" onClick={() => setShowForm(false)} className="btn-secondary flex-1">Hủy</button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {!selectedRoomTypeId ? (
                <div className="card-static p-12 text-center">
                    <p className="text-lg text-gray-400">Chọn khách sạn và loại phòng để xem danh sách phòng</p>
                </div>
            ) : loading ? (
                <div className="space-y-3">{[...Array(3)].map((_, i) => <div key={i} className="h-16 skeleton rounded-lg" />)}</div>
            ) : (
                <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
                    {rooms.map(room => (
                        <div key={room.id} className="card-static p-4">
                            <div className="flex items-center justify-between mb-3">
                                <h3 className="text-lg font-bold text-navy-900">#{room.roomNumber}</h3>
                                <span className={`badge ${STATUS_COLORS[room.status]}`}>{STATUS_LABELS[room.status]}</span>
                            </div>
                            <p className="text-xs text-gray-500 mb-3">Tầng {room.floor ?? "—"}</p>
                            <select
                                className="input !py-1.5 !text-xs"
                                value={room.status}
                                onChange={(e) => handleStatusChange(room.id, e.target.value)}
                            >
                                <option value="AVAILABLE">Trống</option>
                                <option value="OCCUPIED">Có khách</option>
                                <option value="CLEANING">Dọn phòng</option>
                                <option value="MAINTENANCE">Bảo trì</option>
                            </select>
                        </div>
                    ))}
                    {rooms.length === 0 && (
                        <div className="col-span-full text-center py-8 text-gray-400">Chưa có phòng nào cho loại phòng này</div>
                    )}
                </div>
            )}
        </div>
    );
}
