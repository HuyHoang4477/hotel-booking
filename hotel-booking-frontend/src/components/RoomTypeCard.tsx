import type { AvailabilitySearchResponse } from "@/lib/api/types";
import Link from "next/link";

function formatPrice(price: number | string | null | undefined) {
    const numericValue = Number(price ?? 0);
    if (!Number.isFinite(numericValue)) {
        return "0 ₫";
    }
    return new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(numericValue);
}

interface RoomTypeCardProps {
    room: AvailabilitySearchResponse;
    checkIn: string;
    checkOut: string;
    guests?: number;
    rooms?: number;
}

export function RoomTypeCard({ room, checkIn, checkOut, guests, rooms = 1 }: RoomTypeCardProps) {
    const selectedGuests = guests && guests > 0 ? guests : room.standardOccupancy;
    const isSoldOut = room.availableRooms <= 0 || room.availableRooms < rooms;
    const bookUrl = `/book?roomTypeId=${room.roomTypeId}&checkIn=${checkIn}&checkOut=${checkOut}&guestCount=${selectedGuests}&roomCount=${rooms}`;

    return (
        <div className={`card overflow-hidden flex flex-col group transition-all duration-300 ${isSoldOut ? "opacity-85" : "hover:shadow-xl hover:-translate-y-1"}`}>
            {/* Room Image */}
            <div className="relative h-48 w-full overflow-hidden bg-navy-900">
                {room.imageUrl ? (
                    <img
                        src={room.imageUrl}
                        alt={room.roomTypeName}
                        className={`h-full w-full object-cover transition-transform duration-500 ${isSoldOut ? "grayscale-[40%]" : "group-hover:scale-105"}`}
                        loading="lazy"
                    />
                ) : (
                    <div className="flex h-full w-full items-center justify-center bg-gradient-to-br from-navy-800 to-navy-700">
                        <svg className="h-10 w-10 text-brand-400 opacity-50" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M3 12l2-2m0 0l7-7 7 7M5 10v10a1 1 0 001 1h3m10-11l2 2m-2-2v10a1 1 0 01-1 1h-3m-6 0a1 1 0 001-1v-4a1 1 0 011-1h2a1 1 0 011 1v4a1 1 0 001 1m-6 0h6" />
                        </svg>
                    </div>
                )}
                <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-black/20 to-transparent" />

                {isSoldOut && (
                    <div className="absolute top-3 left-3 rounded-full bg-danger-600 px-3 py-1 text-xs font-semibold text-white shadow">
                        Hết phòng
                    </div>
                )}

                <div className="absolute top-3 right-3 rounded-full bg-black/60 px-3 py-1 text-xs font-semibold text-white backdrop-blur-md">
                    {room.standardOccupancy}–{room.maxOccupancy} khách
                </div>

                <div className="absolute bottom-3 left-4 right-4">
                    <h3 className="font-heading text-lg font-bold text-white line-clamp-1 drop-shadow-sm">
                        {room.roomTypeName}
                    </h3>
                    <p className="text-xs text-navy-200 line-clamp-1">{room.hotelName}</p>
                </div>
            </div>

            {/* Body */}
            <div className="flex flex-1 flex-col justify-between p-5">
                <div className="grid grid-cols-3 gap-2 text-center">
                    <div className="rounded-xl bg-gray-50 px-2 py-2">
                        <p className="text-[11px] text-gray-500">Giá/đêm</p>
                        <p className="mt-0.5 font-bold text-brand-600 text-xs sm:text-sm">
                            {formatPrice(room.pricePerNight)}
                        </p>
                    </div>
                    <div className="rounded-xl bg-gray-50 px-2 py-2">
                        <p className="text-[11px] text-gray-500">Số đêm</p>
                        <p className="mt-0.5 font-bold text-navy-800 text-xs sm:text-sm">{room.nights} đêm</p>
                    </div>
                    <div className="rounded-xl bg-gray-50 px-2 py-2">
                        <p className="text-[11px] text-gray-500">Tình trạng</p>
                        <p className={`mt-0.5 font-bold text-xs sm:text-sm ${isSoldOut || room.availableRooms <= 2 ? "text-danger-600" : "text-success-600"}`}>
                            {room.availableRooms <= 0 ? "Hết phòng" : `${room.availableRooms} phòng`}
                        </p>
                    </div>
                </div>

                <div className="mt-5 flex items-center justify-between border-t border-gray-100 pt-4">
                    <div>
                        <p className="text-xs text-gray-500">
                            Tổng cộng ({room.nights} đêm{rooms > 1 ? ` × ${rooms} phòng` : ""})
                        </p>
                        <p className="text-lg font-bold text-navy-900">{formatPrice(room.totalPrice)}</p>
                    </div>
                    {isSoldOut ? (
                        <button type="button" disabled className="btn-secondary cursor-not-allowed">
                            Hết phòng
                        </button>
                    ) : (
                        <Link href={bookUrl} className="btn-primary">
                            Đặt ngay
                        </Link>
                    )}
                </div>
            </div>
        </div>
    );
}
