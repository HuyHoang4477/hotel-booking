"use client";

import { useAuth } from "@/lib/auth/AuthContext";
import { adminDashboardApi, hotelApi } from "@/lib/api/endpoints";
import { useEffect, useState } from "react";
import type { DashboardSummaryResponse, HotelResponse } from "@/lib/api/types";

export default function AdminDashboardPage() {
    const { user } = useAuth();
    const [summary, setSummary] = useState<DashboardSummaryResponse | null>(null);
    const [hotels, setHotels] = useState<HotelResponse[]>([]);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        const load = async () => {
            try {
                const token = ""; // HttpOnly session is attached by the Next.js API proxy.
                const [sumData, hotelData] = await Promise.all([
                    adminDashboardApi.summary(token),
                    hotelApi.list(),
                ]);
                setSummary(sumData);
                setHotels(hotelData);
            } catch (err) {
                console.error("Failed to load dashboard:", err);
            } finally {
                setLoading(false);
            }
        };
        load();
    }, []);

    const formatVND = (amount: number) =>
        new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(amount);

    if (loading) {
        return (
            <div className="space-y-6">
                <div className="h-8 w-48 skeleton rounded" />
                <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
                    {[...Array(8)].map((_, i) => (
                        <div key={i} className="card-static p-6"><div className="h-16 skeleton rounded" /></div>
                    ))}
                </div>
            </div>
        );
    }

    const stats = [
        { label: "Booking hôm nay", value: summary?.totalBookingsToday ?? 0, icon: "📋", color: "bg-blue-50 text-blue-600" },
        { label: "Tổng booking", value: summary?.totalBookingsAll ?? 0, icon: "📦", color: "bg-indigo-50 text-indigo-600" },
        { label: "Confirmed hôm nay", value: summary?.confirmedBookingsToday ?? 0, icon: "✅", color: "bg-emerald-50 text-emerald-600" },
        { label: "Pending hôm nay", value: summary?.pendingBookingsToday ?? 0, icon: "⏳", color: "bg-amber-50 text-amber-600" },
        { label: "Doanh thu hôm nay", value: formatVND(summary?.revenueToday ?? 0), icon: "💰", color: "bg-green-50 text-green-600" },
        { label: "Doanh thu tháng", value: formatVND(summary?.revenueThisMonth ?? 0), icon: "📈", color: "bg-teal-50 text-teal-600" },
        { label: "Tổng khách sạn", value: summary?.totalHotels ?? 0, icon: "🏨", color: "bg-purple-50 text-purple-600" },
        { label: "Tổng phòng", value: summary?.totalRooms ?? 0, icon: "🛏️", color: "bg-pink-50 text-pink-600" },
    ];

    return (
        <div className="space-y-8">
            {/* Header */}
            <div>
                <h1 className="text-2xl font-bold text-navy-900">Dashboard</h1>
                <p className="mt-1 text-sm text-gray-500">
                    Tổng quan hệ thống — {new Date().toLocaleDateString("vi-VN", { weekday: "long", year: "numeric", month: "long", day: "numeric" })}
                </p>
            </div>

            {/* Stats grid */}
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
                {stats.map((stat) => (
                    <div key={stat.label} className="card-static overflow-hidden p-5 transition-shadow hover:shadow-md">
                        <div className="flex items-center justify-between">
                            <div>
                                <p className="text-xs font-medium uppercase tracking-wide text-gray-500">{stat.label}</p>
                                <p className="mt-2 text-2xl font-bold text-navy-900">{stat.value}</p>
                            </div>
                            <div className={`flex h-12 w-12 items-center justify-center rounded-xl ${stat.color} text-xl`}>
                                {stat.icon}
                            </div>
                        </div>
                    </div>
                ))}
            </div>

            {/* Quick links */}
            <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
                {/* Hotels overview */}
                <div className="card-static p-6">
                    <div className="mb-4 flex items-center justify-between">
                        <h2 className="text-lg font-semibold text-navy-900">Khách sạn</h2>
                        <a href="/admin/hotels" className="text-sm font-medium text-brand-500 hover:text-brand-600">
                            Xem tất cả →
                        </a>
                    </div>
                    {hotels.length === 0 ? (
                        <p className="text-sm text-gray-400">Chưa có khách sạn nào</p>
                    ) : (
                        <div className="space-y-3">
                            {hotels.slice(0, 5).map((hotel) => (
                                <div key={hotel.id} className="flex items-center gap-3 rounded-lg border border-gray-100 p-3 transition-colors hover:bg-gray-50">
                                    <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-brand-50 text-lg">
                                        🏨
                                    </div>
                                    <div className="flex-1 min-w-0">
                                        <p className="truncate text-sm font-medium text-gray-900">{hotel.name}</p>
                                        <p className="truncate text-xs text-gray-500">{hotel.address}</p>
                                    </div>
                                    <span className={`badge ${hotel.active ? "badge-success" : "badge-danger"}`}>
                                        {hotel.active ? "Hoạt động" : "Tạm đóng"}
                                    </span>
                                </div>
                            ))}
                        </div>
                    )}
                </div>

                {/* System info */}
                <div className="card-static p-6">
                    <h2 className="mb-4 text-lg font-semibold text-navy-900">Hệ thống</h2>
                    <div className="space-y-4">
                        <div className="flex items-center justify-between rounded-lg bg-slate-50 p-3">
                            <span className="text-sm text-gray-600">Tổng người dùng</span>
                            <span className="text-lg font-bold text-navy-900">{summary?.totalUsers ?? 0}</span>
                        </div>
                        <div className="flex items-center justify-between rounded-lg bg-slate-50 p-3">
                            <span className="text-sm text-gray-600">Tổng phòng vật lý</span>
                            <span className="text-lg font-bold text-navy-900">{summary?.totalRooms ?? 0}</span>
                        </div>
                        <div className="flex items-center justify-between rounded-lg bg-slate-50 p-3">
                            <span className="text-sm text-gray-600">Tổng khách sạn</span>
                            <span className="text-lg font-bold text-navy-900">{summary?.totalHotels ?? 0}</span>
                        </div>
                        <div className="mt-4 rounded-lg border border-blue-100 bg-blue-50/50 p-4">
                            <p className="text-xs font-medium text-blue-600">💡 Mẹo</p>
                            <p className="mt-1 text-xs text-blue-700">
                                Sử dụng menu bên trái để quản lý khách sạn, phòng, booking và nhân viên.
                            </p>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    );
}
