"use client";

import { useEffect, useState } from "react";
import { hotelApi } from "@/lib/api/endpoints";
import type { HotelResponse, CreateHotelRequest, UpdateHotelRequest } from "@/lib/api/types";
import { useToast } from "@/components/Toast";

export default function AdminHotelsPage() {
    const { toast } = useToast();
    const [hotels, setHotels] = useState<HotelResponse[]>([]);
    const [loading, setLoading] = useState(true);
    const [showForm, setShowForm] = useState(false);
    const [editId, setEditId] = useState<number | null>(null);
    const [form, setForm] = useState({ name: "", address: "", phone: "", active: true });
    const [saving, setSaving] = useState(false);

    const token = ""; // HttpOnly session is attached by the Next.js API proxy.

    const load = async () => {
        try {
            const data = await hotelApi.list();
            setHotels(data);
        } catch (err) {
            toast("error", err instanceof Error ? err.message : "Không thể tải danh sách khách sạn");
        } finally {
            setLoading(false);
        }
    };
    useEffect(() => { void load(); }, []); // eslint-disable-line react-hooks/exhaustive-deps

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setSaving(true);
        try {
            if (editId) {
                await hotelApi.update(editId, form as UpdateHotelRequest, token);
                toast("success", "Đã cập nhật khách sạn");
            } else {
                const { active: _ignored, ...createPayload } = form;
                void _ignored;
                await hotelApi.create(createPayload as CreateHotelRequest, token);
                toast("success", "Đã thêm khách sạn mới");
            }
            setShowForm(false);
            setEditId(null);
            setForm({ name: "", address: "", phone: "", active: true });
            await load();
        } catch (err) {
            toast("error", err instanceof Error ? err.message : "Không thể lưu thông tin khách sạn");
        } finally {
            setSaving(false);
        }
    };

    const handleEdit = (hotel: HotelResponse) => {
        setEditId(hotel.id);
        setForm({ name: hotel.name, address: hotel.address, phone: hotel.phone ?? "", active: hotel.active });
        setShowForm(true);
    };

    const handleToggleLock = async (hotel: HotelResponse) => {
        const msg = hotel.active
            ? `Khóa khách sạn "${hotel.name}"? Khách sẽ không thể đặt phòng trong thời gian tạm khóa.`
            : `Mở khóa lại khách sạn "${hotel.name}"?`;
        if (!confirm(msg)) return;
        try {
            const updated = await hotelApi.toggleActive(hotel.id, token);
            toast("success", updated.active ? `Đã mở khóa "${updated.name}"` : `Đã khóa "${updated.name}"`);
            await load();
        } catch (err) {
            toast("error", err instanceof Error ? err.message : "Không thể thay đổi trạng thái khách sạn");
        }
    };

    return (
        <div className="space-y-6">
            <div className="flex items-center justify-between">
                <div>
                    <h1 className="text-2xl font-bold text-navy-900">Quản lý Khách sạn</h1>
                    <p className="mt-1 text-sm text-gray-500">{hotels.length} khách sạn</p>
                </div>
                <button
                    type="button"
                    onClick={() => { setShowForm(true); setEditId(null); setForm({ name: "", address: "", phone: "", active: true }); }}
                    className="btn-primary"
                >
                    + Thêm khách sạn
                </button>
            </div>

            {/* Form modal */}
            {showForm && (
                <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 backdrop-blur-sm" onClick={() => setShowForm(false)}>
                    <div className="card-static w-full max-w-md p-6" onClick={(e) => e.stopPropagation()}>
                        <h2 className="mb-4 text-lg font-semibold">{editId ? "Sửa" : "Thêm"} Khách sạn</h2>
                        <form onSubmit={handleSubmit} className="space-y-4">
                            <div>
                                <label className="label">Tên khách sạn *</label>
                                <input className="input" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
                            </div>
                            <div>
                                <label className="label">Địa chỉ *</label>
                                <input className="input" value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} required />
                            </div>
                            <div>
                                <label className="label">Số điện thoại</label>
                                <input className="input" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
                            </div>
                            {editId && (
                                <label className="flex items-center gap-2 text-sm text-gray-700">
                                    <input
                                        type="checkbox"
                                        checked={form.active}
                                        onChange={(e) => setForm({ ...form, active: e.target.checked })}
                                        className="h-4 w-4 rounded border-gray-300"
                                    />
                                    <span>Đang hoạt động (bỏ chọn để khóa khách sạn)</span>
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

            {/* Table */}
            {loading ? (
                <div className="space-y-3">{[...Array(3)].map((_, i) => <div key={i} className="h-16 skeleton rounded-lg" />)}</div>
            ) : (
                <div className="card-static overflow-x-auto">
                    <table className="w-full text-sm">
                        <thead className="border-b border-gray-100 bg-slate-50">
                            <tr>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">ID</th>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">Tên</th>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">Địa chỉ</th>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">SĐT</th>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">Trạng thái</th>
                                <th className="px-4 py-3 text-right font-medium text-gray-500">Hành động</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-gray-50">
                            {hotels.map((hotel) => (
                                <tr key={hotel.id} className="transition-colors hover:bg-slate-50/50">
                                    <td className="px-4 py-3 font-mono text-xs text-gray-400">#{hotel.id}</td>
                                    <td className="px-4 py-3 font-medium text-gray-900">{hotel.name}</td>
                                    <td className="px-4 py-3 text-gray-600 max-w-xs truncate">{hotel.address}</td>
                                    <td className="px-4 py-3 text-gray-600">{hotel.phone ?? "—"}</td>
                                    <td className="px-4 py-3">
                                        <span className={`badge ${hotel.active ? "badge-success" : "badge-danger"}`}>
                                            {hotel.active ? "Hoạt động" : "Tạm khóa"}
                                        </span>
                                    </td>
                                    <td className="px-4 py-3 text-right whitespace-nowrap">
                                        <button type="button" onClick={() => handleEdit(hotel)} className="btn-ghost btn-sm mr-1">Sửa</button>
                                        <button
                                            type="button"
                                            onClick={() => handleToggleLock(hotel)}
                                            className={`btn-ghost btn-sm ${hotel.active ? "!text-red-500" : "!text-emerald-600"}`}
                                        >
                                            {hotel.active ? "Khóa" : "Mở khóa"}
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
