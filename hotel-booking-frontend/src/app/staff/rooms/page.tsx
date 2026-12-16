"use client";

import { useEffect, useState } from "react";
import { useAuth } from "@/lib/auth/AuthContext";
import { hotelApi, roomApi, roomTypeApi } from "@/lib/api/endpoints";
import type { HotelResponse, RoomResponse, RoomTypeResponse } from "@/lib/api/types";
import { useToast } from "@/components/Toast";

const STATUS_COLORS: Record<string, string> = { AVAILABLE: "badge-success", OCCUPIED: "badge-info", CLEANING: "badge-warning", MAINTENANCE: "badge-danger" };
const STATUS_LABELS: Record<string, string> = { AVAILABLE: "Trống", OCCUPIED: "Có khách", CLEANING: "Dọn phòng", MAINTENANCE: "Bảo trì" };

export default function StaffRoomsPage() {
    const { user, loading: authLoading } = useAuth();
    const { toast } = useToast();
    const [hotels, setHotels] = useState<HotelResponse[]>([]);
    const [selectedHotelId, setSelectedHotelId] = useState<number | undefined>();
    const [roomTypes, setRoomTypes] = useState<RoomTypeResponse[]>([]);
    const [selectedRoomTypeId, setSelectedRoomTypeId] = useState<number | undefined>();
    const [rooms, setRooms] = useState<RoomResponse[]>([]);
    const [loading, setLoading] = useState(true);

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
        setSelectedRoomTypeId(undefined);
        setRooms([]);
        roomTypeApi.list(activeHotelId)
            .then(setRoomTypes)
            .catch(() => toast("error", "Không thể tải danh sách loại phòng"))
            .finally(() => setLoading(false));
    }, [activeHotelId, toast]);

    useEffect(() => {
        if (!selectedRoomTypeId) return;
        setLoading(true);
        roomApi.listByRoomType(selectedRoomTypeId, token)
            .then(setRooms)
            .catch(() => toast("error", "Không thể tải danh sách phòng"))
            .finally(() => setLoading(false));
    }, [selectedRoomTypeId, toast]);

    const handleStatusChange = async (roomId: number, status: string) => {
        try {
            await roomApi.updateStatus(roomId, { status: status as RoomResponse["status"] }, token);
            toast("success", "Đã cập nhật trạng thái phòng");
            if (selectedRoomTypeId) {
                const refreshed = await roomApi.listByRoomType(selectedRoomTypeId, token);
                setRooms(refreshed);
            }
        } catch (err) {
            toast("error", err instanceof Error ? err.message : "Không thể đổi trạng thái phòng");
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
            <h1 className="text-2xl font-bold text-navy-900">Quản lý trạng thái Phòng</h1>

            <div className="flex flex-wrap gap-3">
                {user?.role === "ROLE_ADMIN" && hotels.length > 0 && (
                    <select className="input !w-auto" value={selectedHotelId ?? ""} onChange={(e) => setSelectedHotelId(Number(e.target.value))}>
                        {hotels.map((h) => <option key={h.id} value={h.id}>{h.name}</option>)}
                    </select>
                )}
                <select className="input !w-auto" value={selectedRoomTypeId ?? ""} onChange={(e) => setSelectedRoomTypeId(Number(e.target.value) || undefined)}>
                    <option value="">Chọn loại phòng</option>
                    {roomTypes.map(rt => <option key={rt.id} value={rt.id}>{rt.name}</option>)}
                </select>
            </div>

            {!selectedRoomTypeId ? (
                <div className="card-static p-12 text-center text-gray-400">Chọn loại phòng để xem</div>
            ) : authLoading || loading ? (
                <div className="grid grid-cols-2 md:grid-cols-4 gap-3">{[...Array(4)].map((_, i) => <div key={i} className="h-28 skeleton rounded-lg" />)}</div>
            ) : (
                <div className="grid grid-cols-2 gap-3 md:grid-cols-3 lg:grid-cols-4">
                    {rooms.map(room => (
                        <div key={room.id} className="card-static p-4">
                            <div className="flex items-center justify-between mb-2">
                                <h3 className="text-lg font-bold text-navy-900">#{room.roomNumber}</h3>
                                <span className={`badge ${STATUS_COLORS[room.status]}`}>{STATUS_LABELS[room.status]}</span>
                            </div>
                            <p className="text-xs text-gray-500 mb-3">Tầng {room.floor ?? "—"}</p>
                            <select className="input !py-1.5 !text-xs" value={room.status} onChange={(e) => handleStatusChange(room.id, e.target.value)}>
                                <option value="AVAILABLE">Trống</option>
                                <option value="OCCUPIED">Có khách</option>
                                <option value="CLEANING">Dọn phòng</option>
                                <option value="MAINTENANCE">Bảo trì</option>
                            </select>
                        </div>
                    ))}
                    {rooms.length === 0 && <div className="col-span-full py-8 text-center text-gray-400">Chưa có phòng</div>}
                </div>
            )}
        </div>
    );
}
