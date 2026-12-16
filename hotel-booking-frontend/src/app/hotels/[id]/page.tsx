"use client";

import { useEffect, useState } from "react";
import { useParams } from "next/navigation";
import Link from "next/link";
import { hotelApi, roomTypeApi } from "@/lib/api/endpoints";
import type { HotelResponse, RoomTypeResponse } from "@/lib/api/types";
import { PageLoading } from "@/components/LoadingSpinner";

function formatPrice(price: number) {
    return new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(price);
}

function getDefaultSearchDates() {
    const now = new Date();
    const fmt = (d: Date) =>
        `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
    return {
        checkIn: fmt(new Date(now.getFullYear(), now.getMonth(), now.getDate() + 1)),
        checkOut: fmt(new Date(now.getFullYear(), now.getMonth(), now.getDate() + 2)),
    };
}

export default function HotelDetailPage() {
    const { id } = useParams<{ id: string }>();
    const [hotel, setHotel] = useState<HotelResponse | null>(null);
    const [roomTypes, setRoomTypes] = useState<RoomTypeResponse[]>([]);
    const [loading, setLoading] = useState(true);
    const [lightboxIndex, setLightboxIndex] = useState<number | null>(null);

    useEffect(() => {
        Promise.all([
            hotelApi.get(Number(id)),
            roomTypeApi.list(Number(id)),
        ]).then(([h, rt]) => {
            setHotel(h);
            setRoomTypes(rt);
        }).catch(() => {}).finally(() => setLoading(false));
    }, [id]);

    if (loading) return <PageLoading />;
    if (!hotel) return <div className="page-container py-10 text-center text-gray-500">Không tìm thấy khách sạn</div>;

    const images = hotel.images && hotel.images.length > 0
        ? hotel.images
        : (hotel.coverImageUrl ? [{ id: 0, imageUrl: hotel.coverImageUrl, caption: hotel.name, primary: true, displayOrder: 0 }] : []);

    const mainImage = images[0];
    const subImages = images.slice(1, 5);

    return (
        <div className="page-container py-8">
            {/* Breadcrumb */}
            <nav className="mb-6 text-sm text-gray-500">
                <Link href="/hotels" className="hover:text-brand-500 transition-colors">Khách sạn</Link>
                <span className="mx-2">/</span>
                <span className="text-navy-800 font-medium">{hotel.name}</span>
            </nav>

            {/* Hotel Title & Info Header */}
            {!hotel.active && (
                <div role="status" className="mb-6 rounded-2xl border border-danger-500/20 bg-danger-50 px-5 py-4 text-sm text-danger-600">
                    <strong>Khách sạn đang tạm khóa:</strong> Cơ sở này hiện tạm ngưng nhận đặt phòng mới. Các hạng phòng bên dưới đang ở trạng thái hết phòng.
                </div>
            )}

            <div className="mb-6 flex flex-col justify-between gap-4 md:flex-row md:items-end">
                <div>
                    <div className="flex flex-wrap items-center gap-3">
                        <h1 className="font-heading text-3xl font-bold text-navy-900 md:text-4xl">{hotel.name}</h1>
                        {!hotel.active && <span className="badge-danger">Tạm khóa</span>}
                    </div>
                    <div className="mt-3 flex flex-wrap items-center gap-4 text-sm text-gray-600">
                        <span className="flex items-center gap-1.5 font-medium text-navy-800">
                            <svg className="h-4 w-4 text-brand-500" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z" />
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M15 11a3 3 0 11-6 0 3 3 0 016 0z" />
                            </svg>
                            {hotel.address}
                        </span>
                        {hotel.phone && (
                            <span className="flex items-center gap-1.5 text-gray-500">
                                <svg className="h-4 w-4 text-gray-400" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M3 5a2 2 0 012-2h3.28a1 1 0 01.948.684l1.498 4.493a1 1 0 01-.502 1.21l-2.257 1.13a11.042 11.042 0 005.516 5.516l1.13-2.257a1 1 0 011.21-.502l4.493 1.498a1 1 0 01.684.949V19a2 2 0 01-2 2h-1C9.716 21 3 14.284 3 6V5z" />
                                </svg>
                                {hotel.phone}
                            </span>
                        )}
                    </div>
                </div>

                {images.length > 0 && (
                    <button
                        onClick={() => setLightboxIndex(0)}
                        className="btn border border-navy-200 bg-white text-navy-800 hover:bg-gray-50 flex items-center gap-2 self-start md:self-auto"
                    >
                        <svg className="h-4 w-4 text-navy-700" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 16l4.586-4.586a2 2 0 012.828 0L16 16m-2-2l1.586-1.586a2 2 0 012.828 0L20 14m-6-6h.01M6 20h12a2 2 0 002-2V6a2 2 0 00-2-2H6a2 2 0 00-2 2v12a2 2 0 002 2z" />
                        </svg>
                        Xem tất cả {images.length} ảnh
                    </button>
                )}
            </div>

            {/* ─── Gallery Grid (Airbnb Style) ─────────────────────────── */}
            {images.length > 0 ? (
                <div className="relative mb-12 overflow-hidden rounded-3xl">
                    <div className="grid h-[320px] grid-cols-1 gap-2 sm:h-[420px] md:h-[480px] md:grid-cols-4 md:grid-rows-2">
                        {/* Main Image */}
                        <div
                            onClick={() => setLightboxIndex(0)}
                            className={`group relative cursor-pointer overflow-hidden bg-navy-950 ${
                                subImages.length > 0 ? "md:col-span-2 md:row-span-2" : "md:col-span-4 md:row-span-2"
                            }`}
                        >
                            <img
                                src={mainImage.imageUrl}
                                alt={mainImage.caption || hotel.name}
                                className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-105"
                            />
                            <div className="absolute inset-0 bg-black/10 transition-colors group-hover:bg-black/0" />
                            {mainImage.caption && (
                                <div className="absolute bottom-3 left-4 rounded-lg bg-black/60 px-3 py-1 text-xs text-white backdrop-blur-sm">
                                    {mainImage.caption}
                                </div>
                            )}
                        </div>

                        {/* Sub Images */}
                        {subImages.map((img, idx) => (
                            <div
                                key={img.id || idx}
                                onClick={() => setLightboxIndex(idx + 1)}
                                className="group relative hidden cursor-pointer overflow-hidden bg-navy-950 md:block"
                            >
                                <img
                                    src={img.imageUrl}
                                    alt={img.caption || `${hotel.name} ${idx + 2}`}
                                    className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-105"
                                />
                                <div className="absolute inset-0 bg-black/10 transition-colors group-hover:bg-black/0" />
                                {img.caption && (
                                    <div className="absolute bottom-2 left-3 rounded bg-black/60 px-2 py-0.5 text-[11px] text-white backdrop-blur-sm line-clamp-1">
                                        {img.caption}
                                    </div>
                                )}
                            </div>
                        ))}
                    </div>
                </div>
            ) : (
                <div className="mb-12 flex h-64 w-full items-center justify-center rounded-3xl bg-gradient-to-br from-navy-800 to-navy-700">
                    <p className="text-navy-300">Chưa có hình ảnh</p>
                </div>
            )}

            {/* ─── Room Types ─────────────────────────────────────────── */}
            <div className="mb-6 flex items-center justify-between">
                <div>
                    <h2 className="section-heading text-2xl">Các loại phòng</h2>
                    <p className="mt-1 text-gray-500">Lựa chọn không gian nghỉ dưỡng lý tưởng dành riêng cho bạn</p>
                </div>
            </div>

            {roomTypes.length === 0 ? (
                <div className="rounded-2xl border border-gray-100 bg-white py-12 text-center text-gray-400">
                    Chưa có loại phòng nào khả dụng.
                </div>
            ) : (
                <div className="grid grid-cols-1 gap-8 md:grid-cols-2 lg:grid-cols-3">
                    {roomTypes.map((rt) => {
                        const isUnavailable = !hotel.active || !rt.active;
                        const defaultDates = getDefaultSearchDates();
                        return (
                        <div key={rt.id} className={`card overflow-hidden flex flex-col group transition-all duration-300 ${isUnavailable ? "opacity-85" : "hover:shadow-xl"}`}>
                            {/* Room Image */}
                            <div className="relative h-48 w-full overflow-hidden bg-navy-900">
                                {rt.imageUrl ? (
                                    <img
                                        src={rt.imageUrl}
                                        alt={rt.name}
                                        className={`h-full w-full object-cover transition-transform duration-500 ${isUnavailable ? "grayscale-[40%]" : "group-hover:scale-110"}`}
                                        loading="lazy"
                                    />
                                ) : (
                                    <div className="flex h-full w-full items-center justify-center bg-gradient-to-br from-navy-800 to-navy-700 text-brand-300">
                                        <svg className="h-10 w-10 opacity-50" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M3 12l2-2m0 0l7-7 7 7M5 10v10a1 1 0 001 1h3m10-11l2 2m-2-2v10a1 1 0 01-1 1h-3m-6 0a1 1 0 001-1v-4a1 1 0 011-1h2a1 1 0 011 1v4a1 1 0 001 1m-6 0h6" />
                                        </svg>
                                    </div>
                                )}
                                {isUnavailable && (
                                    <div className="absolute top-3 left-3 rounded-full bg-danger-600 px-3 py-1 text-xs font-semibold text-white shadow">
                                        Hết phòng
                                    </div>
                                )}
                                <div className="absolute top-3 right-3 rounded-full bg-black/60 px-3 py-1 text-xs font-semibold text-white backdrop-blur-md">
                                    {rt.standardOccupancy}–{rt.maxOccupancy} khách
                                </div>
                            </div>

                            {/* Room Details */}
                            <div className="flex flex-1 flex-col justify-between p-6">
                                <div>
                                    <h3 className="font-heading text-xl font-bold text-navy-900 group-hover:text-brand-600 transition-colors">
                                        {rt.name}
                                    </h3>
                                    {rt.description && (
                                        <p className="mt-2 text-sm text-gray-500 line-clamp-2 leading-relaxed">
                                            {rt.description}
                                        </p>
                                    )}
                                </div>

                                <div className="mt-6 border-t border-gray-100 pt-4">
                                    <div className="flex items-baseline justify-between mb-4">
                                        <div>
                                            <span className="text-xs text-gray-400">Giá mỗi đêm từ</span>
                                            <p className="font-heading text-2xl font-bold text-brand-600">
                                                {formatPrice(rt.basePricePerNight)}
                                            </p>
                                        </div>
                                    </div>

                                    {isUnavailable ? (
                                        <button type="button" disabled className="btn-secondary w-full cursor-not-allowed">
                                            Hết phòng
                                        </button>
                                    ) : (
                                        <Link
                                            href={`/search?hotelId=${hotel.id}&checkIn=${defaultDates.checkIn}&checkOut=${defaultDates.checkOut}&guests=${rt.standardOccupancy}&rooms=1`}
                                            className="btn-primary w-full text-center"
                                        >
                                            Chọn phòng này
                                        </Link>
                                    )}
                                </div>
                            </div>
                        </div>
                        );
                    })}
                </div>
            )}

            {/* ─── Lightbox Modal ─────────────────────────────────────── */}
            {lightboxIndex !== null && images.length > 0 && (
                <div
                    className="fixed inset-0 z-50 flex items-center justify-center bg-black/90 p-4 backdrop-blur-md animate-fade-in"
                    onClick={() => setLightboxIndex(null)}
                >
                    {/* Close button */}
                    <button
                        onClick={() => setLightboxIndex(null)}
                        className="absolute top-6 right-6 z-10 flex h-10 w-10 items-center justify-center rounded-full bg-white/10 text-white hover:bg-white/20 transition-colors"
                        aria-label="Đóng"
                    >
                        <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
                        </svg>
                    </button>

                    {/* Prev button */}
                    <button
                        onClick={(e) => {
                            e.stopPropagation();
                            setLightboxIndex((prev) => (prev !== null ? (prev - 1 + images.length) % images.length : 0));
                        }}
                        className="absolute left-4 z-10 flex h-12 w-12 items-center justify-center rounded-full bg-white/10 text-white hover:bg-white/20 transition-colors"
                        aria-label="Ảnh trước"
                    >
                        <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M15 19l-7-7 7-7" />
                        </svg>
                    </button>

                    {/* Image & Caption Container */}
                    <div className="relative max-h-[85vh] max-w-5xl overflow-hidden rounded-2xl" onClick={(e) => e.stopPropagation()}>
                        <img
                            src={images[lightboxIndex].imageUrl}
                            alt={images[lightboxIndex].caption || hotel.name}
                            className="max-h-[75vh] w-auto max-w-full rounded-2xl object-contain shadow-2xl"
                        />
                        <div className="mt-3 flex items-center justify-between text-white">
                            <p className="text-sm font-medium">{images[lightboxIndex].caption || hotel.name}</p>
                            <span className="text-xs text-gray-400">
                                {lightboxIndex + 1} / {images.length}
                            </span>
                        </div>
                    </div>

                    {/* Next button */}
                    <button
                        onClick={(e) => {
                            e.stopPropagation();
                            setLightboxIndex((prev) => (prev !== null ? (prev + 1) % images.length : 0));
                        }}
                        className="absolute right-4 z-10 flex h-12 w-12 items-center justify-center rounded-full bg-white/10 text-white hover:bg-white/20 transition-colors"
                        aria-label="Ảnh tiếp theo"
                    >
                        <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 5l7 7-7 7" />
                        </svg>
                    </button>
                </div>
            )}
        </div>
    );
}

