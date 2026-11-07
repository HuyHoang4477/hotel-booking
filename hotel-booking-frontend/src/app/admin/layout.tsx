"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useAuth } from "@/lib/auth/AuthContext";
import { useState } from "react";

const NAV_ITEMS = [
    { href: "/admin", label: "Dashboard", icon: "📊" },
    { href: "/admin/bookings", label: "Đặt phòng", icon: "📋" },
    { href: "/admin/hotels", label: "Khách sạn", icon: "🏨" },
    { href: "/admin/room-types", label: "Loại phòng", icon: "🛏️" },
    { href: "/admin/rooms", label: "Phòng", icon: "🚪" },
    { href: "/admin/users", label: "Người dùng", icon: "👥" },
    { href: "/admin/payments", label: "Thanh toán", icon: "💳" },
    { href: "/admin/reports", label: "Báo cáo", icon: "📈" },
];

export default function AdminLayout({ children }: { children: React.ReactNode }) {
    const pathname = usePathname();
    const { user, logout } = useAuth();
    const [sidebarOpen, setSidebarOpen] = useState(false);

    return (
        <div className="flex min-h-screen bg-slate-50">
            {/* Sidebar */}
            <aside
                className={`fixed inset-y-0 left-0 z-40 w-64 transform bg-navy-900 transition-transform duration-300 ease-in-out lg:static lg:translate-x-0 ${
                    sidebarOpen ? "translate-x-0" : "-translate-x-full"
                }`}
            >
                <div className="flex h-full flex-col">
                    {/* Logo */}
                    <div className="flex h-16 items-center gap-3 border-b border-white/10 px-6">
                        <span className="text-2xl">🏛️</span>
                        <div>
                            <h1 className="text-lg font-bold text-white">LuxStay</h1>
                            <p className="text-[10px] uppercase tracking-widest text-brand-400">Admin Panel</p>
                        </div>
                    </div>

                    {/* Navigation */}
                    <nav className="flex-1 space-y-1 overflow-y-auto px-3 py-4">
                        {NAV_ITEMS.map((item) => {
                            const isActive = pathname === item.href ||
                                (item.href !== "/admin" && pathname.startsWith(item.href));
                            return (
                                <Link
                                    key={item.href}
                                    href={item.href}
                                    onClick={() => setSidebarOpen(false)}
                                    className={`flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-all duration-200 ${
                                        isActive
                                            ? "bg-brand-400/15 text-brand-400"
                                            : "text-slate-400 hover:bg-white/5 hover:text-white"
                                    }`}
                                >
                                    <span className="text-lg">{item.icon}</span>
                                    {item.label}
                                </Link>
                            );
                        })}
                    </nav>

                    {/* User info */}
                    <div className="border-t border-white/10 p-4">
                        <div className="flex items-center gap-3">
                            <div className="flex h-9 w-9 items-center justify-center rounded-full bg-brand-400/20 text-sm font-bold text-brand-400">
                                {user?.email?.[0]?.toUpperCase() ?? "A"}
                            </div>
                            <div className="flex-1 min-w-0">
                                <p className="truncate text-sm font-medium text-white">{user?.email ?? "Admin"}</p>
                                <p className="text-[11px] text-slate-500">Administrator</p>
                            </div>
                        </div>
                        <div className="mt-3 flex gap-2">
                            <Link href="/" className="btn-ghost btn-sm flex-1 !text-xs !text-slate-400 hover:!text-white">
                                ← Trang chủ
                            </Link>
                            <button onClick={logout} className="btn-ghost btn-sm flex-1 !text-xs !text-red-400 hover:!text-red-300">
                                Đăng xuất
                            </button>
                        </div>
                    </div>
                </div>
            </aside>

            {/* Overlay for mobile */}
            {sidebarOpen && (
                <div className="fixed inset-0 z-30 bg-black/50 lg:hidden" onClick={() => setSidebarOpen(false)} />
            )}

            {/* Main content */}
            <div className="flex flex-1 flex-col">
                {/* Top bar */}
                <header className="sticky top-0 z-20 flex h-16 items-center gap-4 border-b border-gray-200 bg-white/80 px-4 backdrop-blur-md lg:px-8">
                    <button
                        className="rounded-lg p-2 text-gray-500 hover:bg-gray-100 lg:hidden"
                        onClick={() => setSidebarOpen(true)}
                    >
                        <svg className="h-5 w-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 6h16M4 12h16M4 18h16" />
                        </svg>
                    </button>
                    <div className="flex-1" />
                    <span className="hidden text-sm text-gray-500 sm:block">
                        Xin chào, <strong className="text-gray-900">{user?.email ?? "Admin"}</strong>
                    </span>
                </header>

                {/* Page content */}
                <main className="flex-1 p-4 lg:p-8">
                    {children}
                </main>
            </div>
        </div>
    );
}
