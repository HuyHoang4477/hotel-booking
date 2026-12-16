"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useState } from "react";
import { useAuth } from "@/lib/auth/AuthContext";

export function Navbar() {
    const { user, loading, logout } = useAuth();
    const pathname = usePathname();
    const [menuOpen, setMenuOpen] = useState(false);
    const [userMenuOpen, setUserMenuOpen] = useState(false);

    const isActive = (path: string) => pathname === path;

    const navLinks = [
        { href: "/", label: "Trang chủ" },
        { href: "/search", label: "Tìm phòng" },
        { href: "/hotels", label: "Khách sạn" },
    ];

    const handleLogout = async () => {
        await logout();
        setUserMenuOpen(false);
        window.location.href = "/";
    };

    return (
        <nav className="sticky top-0 z-50 glass border-b border-gray-100/50">
            <div className="page-container">
                <div className="flex h-16 items-center justify-between">
                    {/* Logo */}
                    <Link href="/" className="flex items-center gap-2.5 group">
                        <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-brand-400 to-brand-600 shadow-sm transition-shadow group-hover:shadow-glow">
                            <svg className="h-5 w-5 text-white" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 21V5a2 2 0 00-2-2H7a2 2 0 00-2 2v16m14 0h2m-2 0h-5m-9 0H3m2 0h5M9 7h1m-1 4h1m4-4h1m-1 4h1m-5 10v-5a1 1 0 011-1h2a1 1 0 011 1v5m-4 0h4" />
                            </svg>
                        </div>
                        <span className="font-heading text-xl font-bold text-navy-900">LuxStay</span>
                    </Link>

                    {/* Desktop nav */}
                    <div className="hidden items-center gap-1 md:flex">
                        {navLinks.map((link) => (
                            <Link
                                key={link.href}
                                href={link.href}
                                className={`rounded-lg px-4 py-2 text-sm font-medium transition-all duration-200 ${
                                    isActive(link.href)
                                        ? "bg-brand-50 text-brand-600"
                                        : "text-gray-600 hover:bg-gray-50 hover:text-navy-900"
                                }`}
                            >
                                {link.label}
                            </Link>
                        ))}
                    </div>

                    {/* Auth area */}
                    <div className="hidden items-center gap-3 md:flex">
                        {loading ? (
                            <div className="h-9 w-24 skeleton rounded-lg" />
                        ) : user ? (
                            <div className="relative">
                                <button
                                    onClick={() => setUserMenuOpen(!userMenuOpen)}
                                    className="flex items-center gap-2 rounded-lg px-3 py-2 text-sm font-medium text-gray-700 transition-colors hover:bg-gray-50"
                                >
                                    <div className="flex h-8 w-8 items-center justify-center rounded-full bg-gradient-to-br from-brand-400 to-brand-600 text-xs font-bold text-white">
                                        {user.email[0].toUpperCase()}
                                    </div>
                                    <span className="max-w-[120px] truncate">{user.email}</span>
                                    <svg className={`h-4 w-4 transition-transform ${userMenuOpen ? "rotate-180" : ""}`} fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 9l-7 7-7-7" />
                                    </svg>
                                </button>

                                {userMenuOpen && (
                                    <>
                                        <div className="fixed inset-0 z-40" onClick={() => setUserMenuOpen(false)} />
                                        <div className="absolute right-0 top-full z-50 mt-2 w-56 animate-slide-down rounded-xl border border-gray-100 bg-white py-2 shadow-glass-lg">
                                            <div className="border-b border-gray-100 px-4 pb-2 mb-1">
                                                <p className="text-xs text-gray-400">Đăng nhập với vai trò</p>
                                                <p className="text-sm font-medium text-navy-800">
                                                    {user.role === "ROLE_ADMIN" ? "Quản trị viên" : user.role === "ROLE_STAFF" ? "Nhân viên" : "Khách hàng"}
                                                </p>
                                            </div>
                                            <Link href="/account/bookings" className="flex w-full items-center gap-2 px-4 py-2 text-sm text-gray-700 hover:bg-gray-50" onClick={() => setUserMenuOpen(false)}>
                                                <svg className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2" /></svg>
                                                Đơn đặt phòng
                                            </Link>
                                            <Link href="/account/profile" className="flex w-full items-center gap-2 px-4 py-2 text-sm text-gray-700 hover:bg-gray-50" onClick={() => setUserMenuOpen(false)}>
                                                <svg className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z" /></svg>
                                                Hồ sơ cá nhân
                                            </Link>
                                            {(user.role === "ROLE_STAFF" || user.role === "ROLE_ADMIN") && (
                                                <Link href="/staff" className="flex w-full items-center gap-2 px-4 py-2 text-sm text-gray-700 hover:bg-gray-50" onClick={() => setUserMenuOpen(false)}>
                                                    <svg className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2V6zm10 0a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2V6zM4 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2v-2zm10 0a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2v-2z" /></svg>
                                                    Dashboard
                                                </Link>
                                            )}
                                            {user.role === "ROLE_ADMIN" && (
                                                <Link href="/admin" className="flex w-full items-center gap-2 px-4 py-2 text-sm text-gray-700 hover:bg-gray-50" onClick={() => setUserMenuOpen(false)}>
                                                    <svg className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M10.325 4.317c.426-1.756 2.924-1.756 3.35 0a1.724 1.724 0 002.573 1.066c1.543-.94 3.31.826 2.37 2.37a1.724 1.724 0 001.066 2.573c1.756.426 1.756 2.924 0 3.35a1.724 1.724 0 00-1.066 2.573c.94 1.543-.826 3.31-2.37 2.37a1.724 1.724 0 00-2.573 1.066c-.426 1.756-2.924 1.756-3.35 0a1.724 1.724 0 00-2.573-1.066c-1.543.94-3.31-.826-2.37-2.37a1.724 1.724 0 00-1.066-2.573c-1.756-.426-1.756-2.924 0-3.35a1.724 1.724 0 001.066-2.573c-.94-1.543.826-3.31 2.37-2.37.996.608 2.296.07 2.572-1.065z" /><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M15 12a3 3 0 11-6 0 3 3 0 016 0z" /></svg>
                                                    Quản trị
                                                </Link>
                                            )}
                                            <div className="my-1 border-t border-gray-100" />
                                            <button onClick={handleLogout} className="flex w-full items-center gap-2 px-4 py-2 text-sm text-danger-600 hover:bg-danger-50">
                                                <svg className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M17 16l4-4m0 0l-4-4m4 4H7m6 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h4a3 3 0 013 3v1" /></svg>
                                                Đăng xuất
                                            </button>
                                        </div>
                                    </>
                                )}
                            </div>
                        ) : (
                            <>
                                <Link href="/login" className="btn-ghost text-sm">Đăng nhập</Link>
                                <Link href="/register" className="btn-primary text-sm">Đăng ký</Link>
                            </>
                        )}
                    </div>

                    {/* Mobile hamburger */}
                    <button className="md:hidden rounded-lg p-2 text-gray-600 hover:bg-gray-50" onClick={() => setMenuOpen(!menuOpen)}>
                        <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                            {menuOpen
                                ? <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
                                : <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 6h16M4 12h16M4 18h16" />
                            }
                        </svg>
                    </button>
                </div>

                {/* Mobile menu */}
                {menuOpen && (
                    <div className="animate-slide-down border-t border-gray-100 pb-4 pt-2 md:hidden">
                        {navLinks.map((link) => (
                            <Link
                                key={link.href}
                                href={link.href}
                                className={`block rounded-lg px-4 py-2.5 text-sm font-medium ${
                                    isActive(link.href) ? "bg-brand-50 text-brand-600" : "text-gray-600"
                                }`}
                                onClick={() => setMenuOpen(false)}
                            >
                                {link.label}
                            </Link>
                        ))}
                        <div className="mt-3 border-t border-gray-100 pt-3 px-4">
                            {user ? (
                                <div className="space-y-2">
                                    <p className="text-sm text-gray-500">{user.email}</p>
                                    <Link href="/account/bookings" className="block text-sm font-medium text-navy-800" onClick={() => setMenuOpen(false)}>Đơn đặt phòng</Link>
                                    <Link href="/account/profile" className="block text-sm font-medium text-navy-800" onClick={() => setMenuOpen(false)}>Hồ sơ cá nhân</Link>
                                    <button onClick={handleLogout} className="text-sm font-medium text-danger-600">Đăng xuất</button>
                                </div>
                            ) : (
                                <div className="flex gap-3">
                                    <Link href="/login" className="btn-secondary flex-1 text-center text-sm" onClick={() => setMenuOpen(false)}>Đăng nhập</Link>
                                    <Link href="/register" className="btn-primary flex-1 text-center text-sm" onClick={() => setMenuOpen(false)}>Đăng ký</Link>
                                </div>
                            )}
                        </div>
                    </div>
                )}
            </div>
        </nav>
    );
}
