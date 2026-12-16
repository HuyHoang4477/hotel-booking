"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { hotelApi } from "@/lib/api/endpoints";
import type { HotelResponse } from "@/lib/api/types";
import { SkeletonCard } from "@/components/LoadingSpinner";

export default function HotelsPage() {
    const [hotels, setHotels] = useState<HotelResponse[]>([]);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        hotelApi.list().then(setHotels).catch(() => {}).finally(() => setLoading(false));
    }, []);

    return (
        <div className="page-container py-8">
            <h1 className="section-heading">Khách sạn</h1>
            <p className="section-subheading">Khám phá hệ thống khách sạn của chúng tôi</p>

            {loading ? (
                <div className="mt-8 grid grid-cols-1 gap-6 md:grid-cols-2 lg:grid-cols-3">
                    {[1, 2, 3].map((i) => <SkeletonCard key={i} />)}
                </div>
            ) : (
                <div className="mt-8 grid grid-cols-1 gap-6 md:grid-cols-2 lg:grid-cols-3">
                    {hotels.map((hotel) => {
                        const coverImg = hotel.coverImageUrl || (hotel.images && hotel.images.length > 0 ? hotel.images[0].imageUrl : null);
                        const imageCount = hotel.images?.length || (coverImg ? 1 : 0);

                        return (
                            <Link key={hotel.id} href={`/hotels/${hotel.id}`} className={`card overflow-hidden group flex flex-col transition-all duration-300 ${hotel.active ? "hover:shadow-xl hover:-translate-y-1" : "opacity-80"}`}>
                                {/* Image / Header */}
                                <div className="relative h-56 w-full overflow-hidden bg-navy-900">
                                    {coverImg ? (
                                        <>
                                            <img
                                                src={coverImg}
                                                alt={hotel.name}
                                                className={`h-full w-full object-cover transition-transform duration-500 ${hotel.active ? "group-hover:scale-110" : "grayscale-[45%]"}`}
                                                loading="lazy"
                                            />
                                            <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-black/20 to-transparent" />
                                        </>
                                    ) : (
                                        <div className="flex h-full w-full items-center justify-center bg-gradient-to-br from-navy-800 to-navy-700">
                                            <svg className="h-12 w-12 text-brand-400 opacity-60" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M19 21V5a2 2 0 00-2-2H7a2 2 0 00-2 2v16m14 0h2m-2 0h-5m-9 0H3m2 0h5M9 7h1m-1 4h1m4-4h1m-1 4h1m-5 10v-5a1 1 0 011-1h2a1 1 0 011 1v5m-4 0h4" />
                                            </svg>
                                        </div>
                                    )}

                                    {!hotel.active && (
                                        <div className="absolute top-3 left-3 rounded-full bg-danger-600 px-3 py-1 text-xs font-semibold text-white shadow">
                                            Tạm khóa
                                        </div>
                                    )}

                                    {/* Photo count badge */}
                                    {imageCount > 0 && (
                                        <div className="absolute top-3 right-3 flex items-center gap-1.5 rounded-full bg-black/60 px-3 py-1 text-xs font-medium text-white backdrop-blur-md">
                                            <svg className="h-3.5 w-3.5 text-brand-300" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 16l4.586-4.586a2 2 0 012.828 0L16 16m-2-2l1.586-1.586a2 2 0 012.828 0L20 14m-6-6h.01M6 20h12a2 2 0 002-2V6a2 2 0 00-2-2H6a2 2 0 00-2 2v12a2 2 0 002 2z" />
                                            </svg>
                                            <span>{imageCount} ảnh</span>
                                        </div>
                                    )}

                                    {/* Hotel name on image */}
                                    <div className="absolute bottom-3 left-4 right-4">
                                        <h2 className="font-heading text-xl font-bold text-white group-hover:text-brand-300 transition-colors drop-shadow-md line-clamp-1">
                                            {hotel.name}
                                        </h2>
                                    </div>
                                </div>

                                {/* Info */}
                                <div className="flex flex-1 flex-col justify-between p-5">
                                    <div>
                                        <div className="flex items-start gap-2 text-sm text-gray-600">
                                            <svg className="mt-0.5 h-4 w-4 flex-shrink-0 text-brand-500" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z" />
                                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M15 11a3 3 0 11-6 0 3 3 0 016 0z" />
                                            </svg>
                                            <span className="line-clamp-2">{hotel.address}</span>
                                        </div>
                                        {hotel.phone && (
                                            <div className="mt-2 flex items-center gap-2 text-sm text-gray-500">
                                                <svg className="h-4 w-4 flex-shrink-0 text-gray-400" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M3 5a2 2 0 012-2h3.28a1 1 0 01.948.684l1.498 4.493a1 1 0 01-.502 1.21l-2.257 1.13a11.042 11.042 0 005.516 5.516l1.13-2.257a1 1 0 011.21-.502l4.493 1.498a1 1 0 01.684.949V19a2 2 0 01-2 2h-1C9.716 21 3 14.284 3 6V5z" />
                                                </svg>
                                                <span>{hotel.phone}</span>
                                            </div>
                                        )}
                                    </div>
                                    <div className="mt-4 flex items-center justify-between border-t border-gray-100 pt-3">
                                        <span className="text-xs text-gray-400 font-medium">Khám phá phòng & giá</span>
                                        <div className="flex items-center text-sm font-semibold text-brand-600 group-hover:text-brand-700">
                                            Chi tiết
                                            <svg className="ml-1 h-4 w-4 transition-transform group-hover:translate-x-1" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 5l7 7-7 7" />
                                            </svg>
                                        </div>
                                    </div>
                                </div>
                            </Link>
                        );
                    })}
                </div>
            )}
        </div>
    );
}
