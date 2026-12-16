"use client";

import Link from "next/link";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import type { BookingResponse, BookingStatus } from "@/lib/api/types";
import { useAuth } from "@/lib/auth/AuthContext";
import { BookingStatusBadge } from "@/components/BookingStatusBadge";
import { CountdownTimer } from "@/components/CountdownTimer";
import { LoadingSpinner, PageLoading } from "@/components/LoadingSpinner";
import { useToast } from "@/components/Toast";

type FilterKey = "ALL" | "PENDING_PAYMENT" | "CONFIRMED" | "CHECKED_IN" | "CHECKED_OUT" | "INACTIVE";

const FILTER_TABS: { key: FilterKey; label: string }[] = [
    { key: "ALL", label: "Tất cả" },
    { key: "PENDING_PAYMENT", label: "Chờ thanh toán" },
    { key: "CONFIRMED", label: "Đã xác nhận" },
    { key: "CHECKED_IN", label: "Đang lưu trú" },
    { key: "CHECKED_OUT", label: "Đã trả phòng" },
    { key: "INACTIVE", label: "Đã huỷ / Hết hạn" },
];

function formatPrice(amount: number) {
    return new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(amount);
}

function formatDate(dateStr: string) {
    const [year, month, day] = dateStr.split("-").map(Number);
    if (!year || !month || !day) return dateStr;
    return new Date(year, month - 1, day).toLocaleDateString("vi-VN", {
        day: "2-digit",
        month: "2-digit",
        year: "numeric",
    });
}

function calculateNights(checkIn: string, checkOut: string) {
    const start = Date.parse(`${checkIn}T00:00:00Z`);
    const end = Date.parse(`${checkOut}T00:00:00Z`);
    if (Number.isNaN(start) || Number.isNaN(end)) return 0;
    return Math.max(0, Math.round((end - start) / (1000 * 60 * 60 * 24)));
}

function canCancel(status: BookingStatus) {
    return status === "PENDING_PAYMENT" || status === "CONFIRMED";
}

export default function AccountBookingsPage() {
    const { user, loading: authLoading } = useAuth();
    const { toast } = useToast();

    const [bookings, setBookings] = useState<BookingResponse[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [activeFilter, setActiveFilter] = useState<FilterKey>("ALL");
    const [cancellingId, setCancellingId] = useState<number | null>(null);
    const [pendingCancel, setPendingCancel] = useState<BookingResponse | null>(null);

    const cancelDialogRef = useRef<HTMLDialogElement | null>(null);
    const pendingCancelRef = useRef<BookingResponse | null>(null);
    pendingCancelRef.current = pendingCancel;

    const loadBookings = useCallback(async () => {
        if (!user || user.role !== "ROLE_GUEST") {
            setLoading(false);
            return;
        }
        setLoading(true);
        setError("");
        try {
            const res = await fetch("/api/bookings/me", { cache: "no-store" });
            const data = await res.json();
            if (!res.ok) {
                setError(data?.message || "Không thể tải danh sách đặt phòng");
                return;
            }
            setBookings(Array.isArray(data) ? data : []);
        } catch {
            setError("Không thể kết nối đến máy chủ");
        } finally {
            setLoading(false);
        }
    }, [user]);

    useEffect(() => {
        if (!authLoading) {
            void loadBookings();
        }
    }, [authLoading, loadBookings]);

    const executeCancel = useCallback(
        async (booking: BookingResponse) => {
            setCancellingId(booking.id);
            try {
                const res = await fetch(`/api/bookings/${booking.id}`, {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ action: "cancel" }),
                });
                const data = await res.json();
                if (!res.ok) {
                    toast("error", data?.message || "Không thể huỷ đơn đặt phòng");
                    return;
                }
                toast("success", `Đã huỷ đơn ${booking.code} thành công`);
                setBookings((prev) => prev.map((b) => (b.id === booking.id ? data : b)));
            } catch {
                toast("error", "Không thể kết nối đến máy chủ");
            } finally {
                setCancellingId(null);
            }
        },
        [toast]
    );

    // Handle native <dialog> close + light-dismiss fallback for browsers without closedby (Safari)
    useEffect(() => {
        const dialog = cancelDialogRef.current;
        if (!dialog) return;

        const handleClose = () => {
            const action = dialog.returnValue;
            dialog.returnValue = "";
            const target = pendingCancelRef.current;
            setPendingCancel(null);
            if (action === "confirm" && target) {
                void executeCancel(target);
            }
        };

        dialog.addEventListener("close", handleClose);

        if (!("closedBy" in HTMLDialogElement.prototype)) {
            const isOutside = (e: PointerEvent) => {
                const rect = dialog.getBoundingClientRect();
                return (
                    e.clientX < rect.left ||
                    e.clientX > rect.right ||
                    e.clientY < rect.top ||
                    e.clientY > rect.bottom
                );
            };
            let pressedOutside = false;
            const handlePointerDown = (e: PointerEvent) => {
                pressedOutside = isOutside(e);
            };
            const handlePointerUp = (e: PointerEvent) => {
                if (pressedOutside && isOutside(e)) {
                    dialog.close("");
                }
            };
            dialog.addEventListener("pointerdown", handlePointerDown);
            dialog.addEventListener("pointerup", handlePointerUp);
            return () => {
                dialog.removeEventListener("close", handleClose);
                dialog.removeEventListener("pointerdown", handlePointerDown);
                dialog.removeEventListener("pointerup", handlePointerUp);
            };
        }

        return () => {
            dialog.removeEventListener("close", handleClose);
        };
    }, [executeCancel]);

    const openCancelModal = (booking: BookingResponse) => {
        setPendingCancel(booking);
        const dialog = cancelDialogRef.current;
        if (dialog && !dialog.open) {
            dialog.showModal();
        }
    };

    const filteredBookings = useMemo(() => {
        if (activeFilter === "ALL") return bookings;
        if (activeFilter === "INACTIVE") {
            return bookings.filter((b) => b.status === "CANCELLED" || b.status === "EXPIRED");
        }
        return bookings.filter((b) => b.status === activeFilter);
    }, [bookings, activeFilter]);

    const counts = useMemo(() => {
        const map: Record<FilterKey, number> = {
            ALL: bookings.length,
            PENDING_PAYMENT: 0,
            CONFIRMED: 0,
            CHECKED_IN: 0,
            CHECKED_OUT: 0,
            INACTIVE: 0,
        };
        for (const b of bookings) {
            if (b.status === "CANCELLED" || b.status === "EXPIRED") {
                map.INACTIVE++;
            } else if (b.status in map) {
                map[b.status as FilterKey]++;
            }
        }
        return map;
    }, [bookings]);

    if (authLoading || loading) {
        return <PageLoading />;
    }

    // Staff/Admin do not have personal guest bookings via /api/bookings/me
    if (user && user.role !== "ROLE_GUEST") {
        return (
            <div className="page-container py-12">
                <div className="card-static mx-auto max-w-xl p-8 text-center">
                    <h1 className="font-heading text-2xl font-bold text-navy-900">Đơn đặt phòng của tôi</h1>
                    <p className="mt-3 text-sm text-gray-600">
                        Tài khoản hiện tại có vai trò{" "}
                        <strong>{user.role === "ROLE_ADMIN" ? "Quản trị viên" : "Nhân viên"}</strong>.
                        Để xem và quản lý đơn đặt phòng của khách sạn, vui lòng truy cập trang quản lý tương ứng.
                    </p>
                    <div className="mt-6 flex flex-wrap justify-center gap-3">
                        <Link href={user.role === "ROLE_ADMIN" ? "/admin/bookings" : "/staff/bookings"} className="btn-primary">
                            Đi tới Quản lý đặt phòng
                        </Link>
                        <Link href="/account/profile" className="btn-secondary">
                            Hồ sơ tài khoản
                        </Link>
                    </div>
                </div>
            </div>
        );
    }

    return (
        <div className="page-container py-8">
            {/* Header */}
            <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
                <div>
                    <h1 className="section-heading">Đơn đặt phòng của tôi</h1>
                    <p className="mt-2 text-sm text-gray-500">
                        Theo dõi trạng thái thanh toán, lịch nhận phòng và quản lý các đơn đặt phòng của bạn.
                    </p>
                </div>
                <div className="flex items-center gap-3">
                    <Link href="/account/profile" className="btn-secondary btn-sm">
                        Hồ sơ cá nhân
                    </Link>
                    <Link href="/search" className="btn-primary btn-sm">
                        Đặt phòng mới
                    </Link>
                </div>
            </div>

            {/* Filter tabs */}
            <div className="mt-6 flex flex-wrap gap-2 border-b border-gray-200 pb-4">
                {FILTER_TABS.map((tab) => {
                    const active = activeFilter === tab.key;
                    return (
                        <button
                            key={tab.key}
                            type="button"
                            onClick={() => setActiveFilter(tab.key)}
                            className={`inline-flex items-center gap-2 rounded-full px-4 py-2 text-sm font-medium transition-all ${
                                active
                                    ? "bg-navy-900 text-white shadow-sm"
                                    : "bg-white text-gray-600 border border-gray-200 hover:bg-gray-50 hover:text-navy-900"
                            }`}
                        >
                            <span>{tab.label}</span>
                            <span
                                className={`rounded-full px-2 py-0.5 text-xs ${
                                    active ? "bg-white/20 text-white" : "bg-gray-100 text-gray-500"
                                }`}
                            >
                                {counts[tab.key]}
                            </span>
                        </button>
                    );
                })}
            </div>

            {/* Error state */}
            {error && (
                <div role="alert" className="mt-6 rounded-xl border border-danger-500/20 bg-danger-50 p-4 text-sm text-danger-600 flex items-center justify-between gap-4">
                    <span>{error}</span>
                    <button type="button" onClick={loadBookings} className="btn-secondary btn-sm">
                        Thử lại
                    </button>
                </div>
            )}

            {/* Empty state */}
            {!error && filteredBookings.length === 0 && (
                <div className="card-static mt-8 p-12 text-center">
                    <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-brand-50 text-brand-500">
                        <svg className="h-7 w-7" fill="none" viewBox="0 0 24 24" stroke="currentColor" aria-hidden="true">
                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2" />
                        </svg>
                    </div>
                    <h2 className="mt-4 font-heading text-xl font-bold text-navy-900">
                        {activeFilter === "ALL" ? "Bạn chưa có đơn đặt phòng nào" : "Không có đơn đặt phòng ở trạng thái này"}
                    </h2>
                    <p className="mt-2 text-sm text-gray-500">
                        Khám phá các khách sạn nổi bật và đặt ngay phòng phù hợp cho kỳ nghỉ của bạn.
                    </p>
                    <Link href="/search" className="btn-primary mt-6 inline-flex">
                        Tìm phòng ngay
                    </Link>
                </div>
            )}

            {/* Booking cards */}
            <div className="mt-6 space-y-4">
                {filteredBookings.map((booking) => {
                    const nights = calculateNights(booking.checkIn, booking.checkOut);
                    const isHoldActive =
                        booking.status === "PENDING_PAYMENT" &&
                        (!booking.holdExpiresAt || Date.parse(booking.holdExpiresAt) > Date.now());
                    const isBusy = cancellingId === booking.id;

                    return (
                        <article key={booking.id} className="card-static overflow-hidden">
                            <div className="flex flex-col gap-4 p-6 lg:flex-row lg:items-center lg:justify-between">
                                {/* Left: booking info */}
                                <div className="space-y-2">
                                    <div className="flex flex-wrap items-center gap-3">
                                        <span className="font-mono text-sm font-bold text-navy-900">
                                            #{booking.code}
                                        </span>
                                        <BookingStatusBadge status={booking.status} />
                                    </div>

                                    <div>
                                        <h2 className="font-heading text-lg font-bold text-navy-900">
                                            {booking.hotelName}
                                        </h2>
                                        <p className="text-sm text-gray-600">{booking.roomTypeName}</p>
                                    </div>

                                    <div className="flex flex-wrap gap-x-6 gap-y-2 pt-1 text-sm text-gray-500">
                                        <span>
                                            Nhận phòng: <strong className="text-navy-800">{formatDate(booking.checkIn)}</strong>
                                        </span>
                                        <span>
                                            Trả phòng: <strong className="text-navy-800">{formatDate(booking.checkOut)}</strong>
                                        </span>
                                        <span>
                                            Thời gian: <strong className="text-navy-800">{nights} đêm</strong>
                                        </span>
                                        <span>
                                            Số khách: <strong className="text-navy-800">{booking.guestCount} khách</strong>
                                        </span>
                                    </div>

                                    {booking.status === "PENDING_PAYMENT" && booking.holdExpiresAt && (
                                        <div className="pt-2">
                                            <CountdownTimer
                                                expiresAt={booking.holdExpiresAt}
                                                onExpired={loadBookings}
                                            />
                                        </div>
                                    )}
                                </div>

                                {/* Right: price & actions */}
                                <div className="flex flex-col items-start gap-3 border-t border-gray-100 pt-4 lg:items-end lg:border-t-0 lg:pt-0">
                                    <div className="text-left lg:text-right">
                                        <p className="text-xs text-gray-400">Tổng thanh toán</p>
                                        <p className="text-xl font-bold text-brand-600">
                                            {formatPrice(booking.totalPrice)}
                                        </p>
                                    </div>

                                    <div className="flex flex-wrap items-center gap-2">
                                        {isHoldActive && (
                                            <Link href={`/book/${booking.id}/payment`} className="btn-primary btn-sm">
                                                Tiếp tục thanh toán
                                            </Link>
                                        )}
                                        {canCancel(booking.status) && (
                                            <button
                                                type="button"
                                                disabled={isBusy}
                                                onClick={() => openCancelModal(booking)}
                                                className="btn-secondary btn-sm text-danger-600 hover:border-danger-500/40 hover:bg-danger-50"
                                            >
                                                {isBusy ? <LoadingSpinner size="sm" /> : "Huỷ đơn"}
                                            </button>
                                        )}
                                    </div>
                                </div>
                            </div>
                        </article>
                    );
                })}
            </div>

            {/* Native modal confirmation <dialog> (per modern-web-guidance dialog & light-dismiss-a-dialog) */}
            <dialog
                ref={cancelDialogRef}
                aria-labelledby="cancel-dialog-title"
                {...({ closedby: "any" } as Record<string, string>)}
                className="w-full max-w-md rounded-2xl border border-gray-100 bg-white p-6 shadow-glass-lg"
            >
                <h1 id="cancel-dialog-title" className="font-heading text-xl font-bold text-navy-900">
                    Xác nhận huỷ đơn đặt phòng
                </h1>
                <p className="mt-2 text-sm text-gray-600">
                    Bạn có chắc chắn muốn huỷ đơn{" "}
                    <strong className="font-mono text-navy-900">{pendingCancel?.code}</strong> tại{" "}
                    <strong>{pendingCancel?.hotelName}</strong>? Phòng đã giữ sẽ được mở lại cho khách khác và thao tác này không thể hoàn tác.
                </p>

                <form method="dialog" className="mt-6 flex justify-end gap-3">
                    <button type="submit" value="keep" autoFocus className="btn-secondary">
                        Giữ lại đơn
                    </button>
                    <button type="submit" value="confirm" className="btn-danger">
                        Xác nhận huỷ
                    </button>
                </form>
            </dialog>
        </div>
    );
}
