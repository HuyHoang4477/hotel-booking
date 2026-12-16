"use client";

import { useSearchParams } from "next/navigation";
import { useEffect, useState, Suspense } from "react";
import { availabilityApi } from "@/lib/api/endpoints";
import type { AvailabilitySearchResponse } from "@/lib/api/types";
import { RoomTypeCard } from "@/components/RoomTypeCard";
import { SearchForm } from "@/components/SearchForm";
import { SkeletonCard, PageLoading } from "@/components/LoadingSpinner";

function SearchContent() {
    const searchParams = useSearchParams();
    const checkIn = searchParams.get("checkIn") || "";
    const checkOut = searchParams.get("checkOut") || "";
    const guests = Number(searchParams.get("guests")) || 2;
    const rooms = Number(searchParams.get("rooms")) || 1;
    const hotelId = searchParams.get("hotelId") || undefined;

    const [results, setResults] = useState<AvailabilitySearchResponse[]>([]);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");
    const [searched, setSearched] = useState(false);

    useEffect(() => {
        if (!checkIn || !checkOut) return;

        const search = async () => {
            setLoading(true);
            setError("");
            try {
                const data = await availabilityApi.search({
                    checkIn,
                    checkOut,
                    guests,
                    rooms,
                    hotelId: hotelId ? Number(hotelId) : undefined,
                });
                setResults(data);
                setSearched(true);
            } catch (err: unknown) {
                const message = err instanceof Error ? err.message : "Không thể tìm kiếm";
                setError(message);
            } finally {
                setLoading(false);
            }
        };

        search();
    }, [checkIn, checkOut, guests, rooms, hotelId]);

    return (
        <div className="page-container py-8">
            {/* Search form */}
            <div className="mb-8">
                <h1 className="section-heading mb-6">Tìm phòng trống</h1>
                <SearchForm
                    defaultCheckIn={checkIn}
                    defaultCheckOut={checkOut}
                    defaultGuests={guests}
                    defaultRooms={rooms}
                    defaultHotelId={hotelId}
                />
            </div>

            {/* Error */}
            {error && (
                <div className="rounded-xl border border-danger-500/20 bg-danger-50 px-5 py-4 text-sm text-danger-600">
                    {error}
                </div>
            )}

            {/* Loading */}
            {loading && (
                <div className="grid grid-cols-1 gap-6 md:grid-cols-2 lg:grid-cols-3">
                    {[1, 2, 3].map((i) => <SkeletonCard key={i} />)}
                </div>
            )}

            {/* Results */}
            {!loading && searched && (
                <>
                    <div className="mb-5 flex items-center justify-between">
                        <p className="text-sm text-gray-500">
                            {results.length > 0
                                ? `Tìm thấy ${results.length} loại phòng phù hợp`
                                : "Không tìm thấy phòng phù hợp với tiêu chí"
                            }
                        </p>
                    </div>

                    {results.length > 0 ? (
                        <div className="grid grid-cols-1 gap-6 md:grid-cols-2 lg:grid-cols-3">
                            {results.map((room) => (
                                <RoomTypeCard
                                    key={`${room.hotelId}-${room.roomTypeId}`}
                                    room={room}
                                    checkIn={checkIn}
                                    checkOut={checkOut}
                                    guests={guests}
                                    rooms={rooms}
                                />
                            ))}
                        </div>
                    ) : (
                        <div className="rounded-2xl border border-gray-100 bg-white py-16 text-center">
                            <svg className="mx-auto h-16 w-16 text-gray-300" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1} d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
                            </svg>
                            <p className="mt-4 text-lg font-medium text-gray-500">Không có phòng trống</p>
                            <p className="mt-1 text-sm text-gray-400">Thử thay đổi ngày hoặc số khách</p>
                        </div>
                    )}
                </>
            )}

            {/* Initial state */}
            {!loading && !searched && !error && (
                <div className="rounded-2xl border border-gray-100 bg-white py-20 text-center">
                    <svg className="mx-auto h-20 w-20 text-brand-200" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1} d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
                    </svg>
                    <p className="mt-4 text-lg font-medium text-gray-500">Chọn ngày và tìm phòng</p>
                    <p className="mt-1 text-sm text-gray-400">Nhập ngày nhận / trả phòng để bắt đầu</p>
                </div>
            )}
        </div>
    );
}

export default function SearchPage() {
    return (
        <Suspense fallback={<PageLoading />}>
            <SearchContent />
        </Suspense>
    );
}

