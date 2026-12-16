"use client";

import Link from "next/link";
import { useSearchParams, useRouter } from "next/navigation";
import { useEffect, useState, Suspense } from "react";
import { roomTypeApi } from "@/lib/api/endpoints";
import type { RoomTypeResponse } from "@/lib/api/types";
import { PageLoading, LoadingSpinner } from "@/components/LoadingSpinner";
import { useToast } from "@/components/Toast";

function formatPrice(price: number) {
    return new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(price);
}

function formatLocalDate(isoDate: string) {
    const [y, m, d] = isoDate.split("-").map(Number);
    if (!y || !m || !d) return isoDate;
    return new Date(y, m - 1, d).toLocaleDateString("vi-VN");
}

function computeNights(checkIn: string, checkOut: string) {
    const start = Date.parse(`${checkIn}T00:00:00Z`);
    const end = Date.parse(`${checkOut}T00:00:00Z`);
    if (Number.isNaN(start) || Number.isNaN(end)) return 0;
    return Math.round((end - start) / (1000 * 60 * 60 * 24));
}

function BookContent() {
    const searchParams = useSearchParams();
    const router = useRouter();
    const { toast } = useToast();

    const roomTypeId = Number(searchParams.get("roomTypeId"));
    const checkIn = searchParams.get("checkIn") || "";
    const checkOut = searchParams.get("checkOut") || "";
    const guestCount = Math.max(1, Number(searchParams.get("guestCount")) || 1);
    const roomCount = Math.min(10, Math.max(1, Number(searchParams.get("roomCount")) || 1));

    const [roomType, setRoomType] = useState<RoomTypeResponse | null>(null);
    const [loading, setLoading] = useState(true);
    const [booking, setBooking] = useState(false);
    const [error, setError] = useState("");

    const nights = checkIn && checkOut ? computeNights(checkIn, checkOut) : 0;

    useEffect(() => {
        if (!Number.isInteger(roomTypeId) || roomTypeId <= 0) {
            setLoading(false);
            return;
        }
        roomTypeApi
            .get(roomTypeId)
            .then(setRoomType)
            .catch(() => setError("Không tìm thấy loại phòng"))
            .finally(() => setLoading(false));
    }, [roomTypeId]);

    const handleHold = async () => {
        setBooking(true);
        setError("");

        try {
            const res = await fetch("/api/bookings/hold", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ roomTypeId, checkIn, checkOut, guestCount, roomCount }),
            });

            const data = await res.json();
            if (!res.ok) {
                setError(data.message || "Không thể giữ chỗ");
                return;
            }

            toast("success", "Giữ chỗ thành công! Bạn có 10 phút để thanh toán.");
            router.push(`/book/${data.id}/payment`);
        } catch {
            setError("Không thể kết nối đến server");
        } finally {
            setBooking(false);
        }
    };

    if (loading) return <PageLoading />;

    if (!roomType || !checkIn || !checkOut || !Number.isFinite(nights) || nights <= 0) {
        return (
            <div className="page-container py-16 text-center">
                <p className="text-gray-600 font-medium">Thông tin đặt phòng hoặc khoảng ngày không hợp lệ.</p>
                <p className="mt-1 text-sm text-gray-400">Ngày trả phòng phải sau ngày nhận phòng ít nhất 1 đêm.</p>
                <Link href="/search" className="btn-primary mt-6 inline-flex">
                    Quay lại tìm phòng
                </Link>
            </div>
        );
    }

    const totalPrice = roomType.basePricePerNight * nights * roomCount;
    const isUnavailable = !roomType.active || roomType.hotelActive === false;

    return (
        <div className="page-container py-8">
            <h1 className="section-heading mb-8">Xác nhận đặt phòng</h1>

            <div className="grid grid-cols-1 gap-8 lg:grid-cols-3">
                {/* Room info */}
                <div className="lg:col-span-2">
                    <div className="card-static overflow-hidden">
                        <div className="bg-gradient-to-r from-navy-800 to-navy-700 px-6 py-5 flex items-center justify-between gap-3">
                            <div>
                                <h2 className="font-heading text-xl font-bold text-white">{roomType.name}</h2>
                                <p className="mt-1 text-sm text-navy-200">{roomType.hotelName}</p>
                            </div>
                            {isUnavailable && <span className="badge-danger">Hết phòng</span>}
                        </div>
                        <div className="p-6">
                            {roomType.description && (
                                <p className="mb-4 text-sm text-gray-600">{roomType.description}</p>
                            )}
                            <div className="grid grid-cols-2 gap-4 sm:grid-cols-5">
                                <div className="rounded-xl bg-gray-50 p-3 text-center">
                                    <p className="text-xs text-gray-400">Nhận phòng</p>
                                    <p className="mt-1 font-semibold text-navy-800">{formatLocalDate(checkIn)}</p>
                                </div>
                                <div className="rounded-xl bg-gray-50 p-3 text-center">
                                    <p className="text-xs text-gray-400">Trả phòng</p>
                                    <p className="mt-1 font-semibold text-navy-800">{formatLocalDate(checkOut)}</p>
                                </div>
                                <div className="rounded-xl bg-gray-50 p-3 text-center">
                                    <p className="text-xs text-gray-400">Số đêm</p>
                                    <p className="mt-1 font-semibold text-navy-800">{nights}</p>
                                </div>
                                <div className="rounded-xl bg-gray-50 p-3 text-center">
                                    <p className="text-xs text-gray-400">Số phòng</p>
                                    <p className="mt-1 font-semibold text-navy-800">{roomCount}</p>
                                </div>
                                <div className="rounded-xl bg-gray-50 p-3 text-center">
                                    <p className="text-xs text-gray-400">Số khách</p>
                                    <p className="mt-1 font-semibold text-navy-800">{guestCount}</p>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>

                {/* Price summary */}
                <div>
                    <div className="card-static sticky top-24 p-6">
                        <h3 className="text-lg font-bold text-navy-900">Chi tiết giá</h3>
                        <div className="mt-4 space-y-3">
                            <div className="flex justify-between text-sm">
                                <span className="text-gray-500">
                                    {formatPrice(roomType.basePricePerNight)} × {nights} đêm{roomCount > 1 ? ` × ${roomCount} phòng` : ""}
                                </span>
                                <span className="font-medium">{formatPrice(totalPrice)}</span>
                            </div>
                            <div className="border-t border-gray-100 pt-3">
                                <div className="flex justify-between">
                                    <span className="text-lg font-bold text-navy-900">Tổng cộng</span>
                                    <span className="text-xl font-bold text-brand-500">{formatPrice(totalPrice)}</span>
                                </div>
                            </div>
                        </div>

                        {error && (
                            <div role="alert" className="mt-4 rounded-xl border border-danger-500/20 bg-danger-50 px-3 py-2 text-sm text-danger-600">
                                {error}
                            </div>
                        )}

                        <button
                            type="button"
                            onClick={handleHold}
                            disabled={booking || isUnavailable}
                            className="btn-primary btn-lg mt-6 w-full"
                        >
                            {isUnavailable ? "Hết phòng" : booking ? <LoadingSpinner size="sm" /> : "Giữ chỗ & Thanh toán"}
                        </button>

                        <p className="mt-3 text-center text-xs text-gray-400">
                            Bạn có 10 phút để hoàn tất thanh toán sau khi giữ chỗ
                        </p>
                    </div>
                </div>
            </div>
        </div>
    );
}

export default function BookPage() {
    return (
        <Suspense fallback={<PageLoading />}>
            <BookContent />
        </Suspense>
    );
}
