"use client";

import { useEffect, useState } from "react";
import { adminUserApi, hotelApi } from "@/lib/api/endpoints";
import type { UserResponse, HotelResponse, CreateStaffRequest } from "@/lib/api/types";

const ROLE_LABELS: Record<string, string> = { ROLE_GUEST: "Khách", ROLE_STAFF: "Nhân viên", ROLE_ADMIN: "Admin" };
const STATUS_BADGE: Record<string, string> = { ACTIVE: "badge-success", LOCKED: "badge-danger", PENDING_VERIFICATION: "badge-warning" };
const STATUS_LABELS: Record<string, string> = { ACTIVE: "Hoạt động", LOCKED: "Khóa", PENDING_VERIFICATION: "Chờ xác thực" };

export default function AdminUsersPage() {
    const [users, setUsers] = useState<UserResponse[]>([]);
    const [hotels, setHotels] = useState<HotelResponse[]>([]);
    const [loading, setLoading] = useState(true);
    const [filterRole, setFilterRole] = useState("");
    const [showForm, setShowForm] = useState(false);
    const [form, setForm] = useState({ fullName: "", email: "", password: "", phone: "", assignedHotelId: 0 });
    const [saving, setSaving] = useState(false);

    const token = ""; // HttpOnly session is attached by the Next.js API proxy.

    const load = async () => {
        setLoading(true);
        try {
            const [uData, hData] = await Promise.all([
                adminUserApi.list(filterRole || undefined, token),
                hotelApi.list(),
            ]);
            setUsers(uData); setHotels(hData);
        } finally { setLoading(false); }
    };
    useEffect(() => { load(); }, [filterRole]);

    const handleCreateStaff = async (e: React.FormEvent) => {
        e.preventDefault(); setSaving(true);
        try {
            await adminUserApi.createStaff(form as CreateStaffRequest, token);
            setShowForm(false);
            await load();
        } catch (err) { console.error(err); }
        finally { setSaving(false); }
    };

    const handleToggleLock = async (id: number) => {
        await adminUserApi.toggleLock(id, token);
        await load();
    };

    const handleAssignHotel = async (userId: number, hotelId: number | null) => {
        await adminUserApi.assignHotel(userId, hotelId, token);
        await load();
    };

    return (
        <div className="space-y-6">
            <div className="flex flex-wrap items-center justify-between gap-4">
                <div>
                    <h1 className="text-2xl font-bold text-navy-900">Quản lý Người dùng</h1>
                    <p className="mt-1 text-sm text-gray-500">{users.length} người dùng</p>
                </div>
                <div className="flex gap-3">
                    <select className="input !w-auto" value={filterRole} onChange={(e) => setFilterRole(e.target.value)}>
                        <option value="">Tất cả vai trò</option>
                        <option value="ROLE_GUEST">Khách</option>
                        <option value="ROLE_STAFF">Nhân viên</option>
                        <option value="ROLE_ADMIN">Admin</option>
                    </select>
                    <button onClick={() => { setShowForm(true); setForm({ fullName: "", email: "", password: "", phone: "", assignedHotelId: hotels[0]?.id ?? 0 }); }} className="btn-primary">
                        + Tạo nhân viên
                    </button>
                </div>
            </div>

            {showForm && (
                <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 backdrop-blur-sm" onClick={() => setShowForm(false)}>
                    <div className="card-static w-full max-w-md p-6" onClick={(e) => e.stopPropagation()}>
                        <h2 className="mb-4 text-lg font-semibold">Tạo tài khoản Nhân viên</h2>
                        <form onSubmit={handleCreateStaff} className="space-y-4">
                            <div><label className="label">Họ tên *</label><input className="input" value={form.fullName} onChange={(e) => setForm({...form, fullName: e.target.value})} required /></div>
                            <div><label className="label">Email *</label><input type="email" className="input" value={form.email} onChange={(e) => setForm({...form, email: e.target.value})} required /></div>
                            <div><label className="label">Mật khẩu *</label><input type="password" className="input" value={form.password} onChange={(e) => setForm({...form, password: e.target.value})} required minLength={6} /></div>
                            <div><label className="label">SĐT</label><input className="input" value={form.phone} onChange={(e) => setForm({...form, phone: e.target.value})} /></div>
                            <div>
                                <label className="label">Khách sạn phụ trách *</label>
                                <select className="input" value={form.assignedHotelId} onChange={(e) => setForm({...form, assignedHotelId: Number(e.target.value)})} required>
                                    {hotels.map(h => <option key={h.id} value={h.id}>{h.name}</option>)}
                                </select>
                            </div>
                            <div className="flex gap-3 pt-2">
                                <button type="submit" disabled={saving} className="btn-primary flex-1">{saving ? "Đang tạo..." : "Tạo"}</button>
                                <button type="button" onClick={() => setShowForm(false)} className="btn-secondary flex-1">Hủy</button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {loading ? (
                <div className="space-y-3">{[...Array(5)].map((_, i) => <div key={i} className="h-16 skeleton rounded-lg" />)}</div>
            ) : (
                <div className="card-static overflow-x-auto">
                    <table className="w-full text-sm">
                        <thead className="border-b border-gray-100 bg-slate-50">
                            <tr>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">ID</th>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">Họ tên</th>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">Email</th>
                                <th className="px-4 py-3 text-center font-medium text-gray-500">Vai trò</th>
                                <th className="px-4 py-3 text-center font-medium text-gray-500">Trạng thái</th>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">KS phụ trách</th>
                                <th className="px-4 py-3 text-right font-medium text-gray-500">Hành động</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-gray-50">
                            {users.map((u) => (
                                <tr key={u.id} className="transition-colors hover:bg-slate-50/50">
                                    <td className="px-4 py-3 font-mono text-xs text-gray-400">#{u.id}</td>
                                    <td className="px-4 py-3 font-medium text-gray-900">{u.fullName}</td>
                                    <td className="px-4 py-3 text-gray-600">{u.email}</td>
                                    <td className="px-4 py-3 text-center"><span className="badge badge-info">{ROLE_LABELS[u.role]}</span></td>
                                    <td className="px-4 py-3 text-center"><span className={`badge ${STATUS_BADGE[u.status]}`}>{STATUS_LABELS[u.status]}</span></td>
                                    <td className="px-4 py-3">
                                        {u.role === "ROLE_STAFF" ? (
                                            <select className="input !py-1 !text-xs !w-auto" value={u.assignedHotelId ?? ""} onChange={(e) => handleAssignHotel(u.id, e.target.value ? Number(e.target.value) : null)}>
                                                <option value="">— Chưa gán —</option>
                                                {hotels.map(h => <option key={h.id} value={h.id}>{h.name}</option>)}
                                            </select>
                                        ) : (
                                            <span className="text-xs text-gray-400">—</span>
                                        )}
                                    </td>
                                    <td className="px-4 py-3 text-right">
                                        <button
                                            onClick={() => handleToggleLock(u.id)}
                                            className={`btn-ghost btn-sm ${u.status === "LOCKED" ? "!text-emerald-600" : "!text-red-500"}`}
                                        >
                                            {u.status === "LOCKED" ? "Mở khóa" : "Khóa"}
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
