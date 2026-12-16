"use client";

import { useEffect, useState } from "react";
import { roomTypeApi, hotelApi } from "@/lib/api/endpoints";
import type { RoomTypeResponse, HotelResponse, CreateRoomTypeRequest, UpdateRoomTypeRequest } from "@/lib/api/types";
import { useToast } from "@/components/Toast";

export default function AdminRoomTypesPage() {
    const { toast } = useToast();
    const [roomTypes, setRoomTypes] = useState<RoomTypeResponse[]>([]);
    const [hotels, setHotels] = useState<HotelResponse[]>([]);
    const [loading, setLoading] = useState(true);
    const [filterHotelId, setFilterHotelId] = useState<number | undefined>();
    const [showForm, setShowForm] = useState(false);
    const [editId, setEditId] = useState<number | null>(null);
    const [form, setForm] = useState({
        hotelId: 0,
        name: "",
        description: "",
        standardOccupancy: 2,
        maxOccupancy: 4,
        basePricePerNight: 0,
        imageUrl: "",
        active: true,
    });
    const [saving, setSaving] = useState(false);

    const token = ""; // HttpOnly session is attached by the Next.js API proxy.

    const load = async () => {
        try {
            const [rtData, hData] = await Promise.all([
                roomTypeApi.list(filterHotelId),
                hotelApi.list(),
            ]);
            setRoomTypes(rtData);
            setHotels(hData);
        } catch (err) {
            toast("error", err instanceof Error ? err.message : "Không thể tải danh sách loại phòng");
        } finally {
            setLoading(false);
        }
    };
    useEffect(() => { void load(); }, [filterHotelId]); // eslint-disable-line react-hooks/exhaustive-deps

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setSaving(true);
        try {
            if (editId) {
                const { hotelId: _ignored, ...rest } = form;
                void _ignored;
                await roomTypeApi.update(editId, rest as UpdateRoomTypeRequest, token);
                toast("success", "Đã cập nhật loại phòng");
            } else {
                const { active: _ignored, ...createPayload } = form;
                void _ignored;
                await roomTypeApi.create(createPayload as CreateRoomTypeRequest, token);
                toast("success", "Đã thêm loại phòng mới");
            }
            setShowForm(false);
            setEditId(null);
            await load();
        } catch (err) {
            toast("error", err instanceof Error ? err.message : "Không thể lưu loại phòng");
        } finally {
            setSaving(false);
        }
    };

    const handleEdit = (rt: RoomTypeResponse) => {
        setEditId(rt.id);
        setForm({
            hotelId: rt.hotelId,
            name: rt.name,
            description: rt.description ?? "",
            standardOccupancy: rt.standardOccupancy,
            maxOccupancy: rt.maxOccupancy,
            basePricePerNight: rt.basePricePerNight,
            imageUrl: rt.imageUrl ?? "",
            active: rt.active,
        });
        setShowForm(true);
    };

    const handleToggleActive = async (rt: RoomTypeResponse) => {
        const msg = rt.active
            ? `Đóng bán loại phòng "${rt.name}"? Loại phòng vẫn hiển thị là "Hết phòng" trên giao diện khách.`
            : `Mở bán lại loại phòng "${rt.name}"?`;
        if (!confirm(msg)) return;
        try {
            const updated = await roomTypeApi.toggleActive(rt.id, token);
            toast("success", updated.active ? `Đã mở bán "${updated.name}"` : `Đã chuyển "${updated.name}" sang Hết phòng`);
            await load();
        } catch (err) {
            toast("error", err instanceof Error ? err.message : "Không thể cập nhật trạng thái loại phòng");
        }
    };

    const formatVND = (v: number) => new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(v);

    return (
        <div className="space-y-6">
            <div className="flex flex-wrap items-center justify-between gap-4">
                <div>
                    <h1 className="text-2xl font-bold text-navy-900">Quản lý Loại phòng</h1>
                    <p className="mt-1 text-sm text-gray-500">{roomTypes.length} loại phòng</p>
                </div>
                <div className="flex gap-3">
                    <select className="input !w-auto" value={filterHotelId ?? ""} onChange={(e) => setFilterHotelId(e.target.value ? Number(e.target.value) : undefined)}>
                        <option value="">Tất cả khách sạn</option>
                        {hotels.map(h => <option key={h.id} value={h.id}>{h.name}</option>)}
                    </select>
                    <button
                        type="button"
                        onClick={() => {
                            setShowForm(true);
                            setEditId(null);
                            setForm({ hotelId: hotels[0]?.id ?? 0, name: "", description: "", standardOccupancy: 2, maxOccupancy: 4, basePricePerNight: 0, imageUrl: "", active: true });
                        }}
                        className="btn-primary"
                    >
                        + Thêm loại phòng
                    </button>
                </div>
            </div>

            {showForm && (
                <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 backdrop-blur-sm" onClick={() => setShowForm(false)}>
                    <div className="card-static w-full max-w-lg p-6" onClick={(e) => e.stopPropagation()}>
                        <h2 className="mb-4 text-lg font-semibold">{editId ? "Sửa" : "Thêm"} Loại phòng</h2>
                        <form onSubmit={handleSubmit} className="space-y-4">
                            {!editId && (
                                <div>
                                    <label className="label">Khách sạn *</label>
                                    <select className="input" value={form.hotelId} onChange={(e) => setForm({ ...form, hotelId: Number(e.target.value) })} required>
                                        {hotels.map(h => <option key={h.id} value={h.id}>{h.name}</option>)}
                                    </select>
                                </div>
                            )}
                            <div><label className="label">Tên loại phòng *</label><input className="input" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required /></div>
                            <div><label className="label">Mô tả</label><textarea className="input" rows={2} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></div>
                            <div className="grid grid-cols-3 gap-3">
                                <div><label className="label">Sức chứa chuẩn</label><input type="number" className="input" min={1} value={form.standardOccupancy} onChange={(e) => setForm({ ...form, standardOccupancy: Number(e.target.value) })} /></div>
                                <div><label className="label">Sức chứa tối đa</label><input type="number" className="input" min={1} max={20} value={form.maxOccupancy} onChange={(e) => setForm({ ...form, maxOccupancy: Number(e.target.value) })} /></div>
                                <div><label className="label">Giá/đêm (VND)</label><input type="number" className="input" min={0} value={form.basePricePerNight} onChange={(e) => setForm({ ...form, basePricePerNight: Number(e.target.value) })} /></div>
                            </div>
                            <div><label className="label">URL ảnh</label><input className="input" value={form.imageUrl} onChange={(e) => setForm({ ...form, imageUrl: e.target.value })} /></div>
                            {editId && (
                                <label className="flex items-center gap-2 text-sm text-gray-700">
                                    <input
                                        type="checkbox"
                                        checked={form.active}
                                        onChange={(e) => setForm({ ...form, active: e.target.checked })}
                                        className="h-4 w-4 rounded border-gray-300"
                                    />
                                    <span>Đang mở bán (bỏ chọn để hiển thị &quot;Hết phòng&quot;)</span>
                                </label>
                            )}
                            <div className="flex gap-3 pt-2">
                                <button type="submit" disabled={saving} className="btn-primary flex-1">{saving ? "Đang lưu..." : "Lưu"}</button>
                                <button type="button" onClick={() => setShowForm(false)} className="btn-secondary flex-1">Hủy</button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {loading ? (
                <div className="space-y-3">{[...Array(3)].map((_, i) => <div key={i} className="h-16 skeleton rounded-lg" />)}</div>
            ) : (
                <div className="card-static overflow-x-auto">
                    <table className="w-full text-sm">
                        <thead className="border-b border-gray-100 bg-slate-50">
                            <tr>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">Tên</th>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">Khách sạn</th>
                                <th className="px-4 py-3 text-center font-medium text-gray-500">Sức chứa</th>
                                <th className="px-4 py-3 text-right font-medium text-gray-500">Giá/đêm</th>
                                <th className="px-4 py-3 text-center font-medium text-gray-500">Trạng thái</th>
                                <th className="px-4 py-3 text-right font-medium text-gray-500">Hành động</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-gray-50">
                            {roomTypes.map((rt) => (
                                <tr key={rt.id} className="transition-colors hover:bg-slate-50/50">
                                    <td className="px-4 py-3 font-medium text-gray-900">{rt.name}</td>
                                    <td className="px-4 py-3 text-gray-600">{rt.hotelName}</td>
                                    <td className="px-4 py-3 text-center text-gray-600">{rt.standardOccupancy}–{rt.maxOccupancy}</td>
                                    <td className="px-4 py-3 text-right font-medium text-gray-900">{formatVND(rt.basePricePerNight)}</td>
                                    <td className="px-4 py-3 text-center">
                                        <span className={`badge ${rt.active ? "badge-success" : "badge-danger"}`}>
                                            {rt.active ? "Đang mở bán" : "Hết phòng"}
                                        </span>
                                    </td>
                                    <td className="px-4 py-3 text-right whitespace-nowrap">
                                        <button type="button" onClick={() => handleEdit(rt)} className="btn-ghost btn-sm mr-1">Sửa</button>
                                        <button
                                            type="button"
                                            onClick={() => handleToggleActive(rt)}
                                            className={`btn-ghost btn-sm ${rt.active ? "!text-red-500" : "!text-emerald-600"}`}
                                        >
                                            {rt.active ? "Đóng bán" : "Mở bán"}
                                        </button>
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            )}
        </div>
    );
}
