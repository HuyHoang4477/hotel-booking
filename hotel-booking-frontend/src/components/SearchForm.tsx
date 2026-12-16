"use client";

import { useRouter } from "next/navigation";
import { FormEvent, useEffect, useState } from "react";

interface SearchFormProps {
    defaultCheckIn?: string;
    defaultCheckOut?: string;
    defaultGuests?: number;
    defaultRooms?: number;
    defaultHotelId?: string;
    compact?: boolean;
    className?: string;
}

function formatLocalDate(date: Date): string {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");
    return `${year}-${month}-${day}`;
}

function addDaysToIsoDate(isoDate: string, days: number): string | null {
    const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(isoDate);
    if (!match) return null;
    const date = new Date(Number(match[1]), Number(match[2]) - 1, Number(match[3]));
    if (Number.isNaN(date.getTime())) return null;
    date.setDate(date.getDate() + days);
    return formatLocalDate(date);
}

function getDefaultDates() {
    const today = new Date();
    const tomorrow = new Date(today.getFullYear(), today.getMonth(), today.getDate() + 1);
    const dayAfter = new Date(today.getFullYear(), today.getMonth(), today.getDate() + 2);
    return {
        today: formatLocalDate(today),
        checkIn: formatLocalDate(tomorrow),
        checkOut: formatLocalDate(dayAfter),
    };
}

export function SearchForm({
    defaultCheckIn,
    defaultCheckOut,
    defaultGuests,
    defaultRooms,
    defaultHotelId,
    compact = false,
    className = "",
}: SearchFormProps) {
    const router = useRouter();
    const defaults = getDefaultDates();

    const [checkIn, setCheckIn] = useState(defaultCheckIn || defaults.checkIn);
    const [checkOut, setCheckOut] = useState(defaultCheckOut || defaults.checkOut);
    const [guests, setGuests] = useState(defaultGuests || 2);
    const [rooms, setRooms] = useState(defaultRooms || 1);

    useEffect(() => {
        if (defaultCheckIn) setCheckIn(defaultCheckIn);
    }, [defaultCheckIn]);

    useEffect(() => {
        if (defaultCheckOut) setCheckOut(defaultCheckOut);
    }, [defaultCheckOut]);

    useEffect(() => {
        if (defaultGuests) setGuests(defaultGuests);
    }, [defaultGuests]);

    useEffect(() => {
        if (defaultRooms) setRooms(defaultRooms);
    }, [defaultRooms]);

    const handleCheckInChange = (val: string) => {
        setCheckIn(val);
        if (val && checkOut && val >= checkOut) {
            const nextDay = addDaysToIsoDate(val, 1);
            if (nextDay) setCheckOut(nextDay);
        }
    };

    const handleSubmit = (e: FormEvent) => {
        e.preventDefault();
        if (!checkIn || !checkOut) return;
        const params = new URLSearchParams({
            checkIn,
            checkOut,
            guests: String(guests),
            rooms: String(rooms),
        });
        if (defaultHotelId) params.set("hotelId", defaultHotelId);
        router.push(`/search?${params.toString()}`);
    };

    const today = defaults.today;

    if (compact) {
        return (
            <form onSubmit={handleSubmit} className={`flex flex-wrap items-end gap-3 ${className}`}>
                <div>
                    <label className="label">Nhận phòng</label>
                    <input type="date" value={checkIn} onChange={(e) => handleCheckInChange(e.target.value)} min={today} className="input" required />
                </div>
                <div>
                    <label className="label">Trả phòng</label>
                    <input type="date" value={checkOut} onChange={(e) => setCheckOut(e.target.value)} min={checkIn || today} className="input" required />
                </div>
                <div>
                    <label className="label">Khách</label>
                    <input type="number" value={guests} onChange={(e) => setGuests(Number(e.target.value))} min={1} max={20} className="input w-20" required />
                </div>
                <button type="submit" className="btn-primary">Tìm</button>
            </form>
        );
    }

    return (
        <form onSubmit={handleSubmit} className={`glass rounded-2xl p-6 shadow-glass-lg ${className}`}>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-5">
                <div>
                    <label className="label text-navy-800">Nhận phòng</label>
                    <input
                        type="date"
                        value={checkIn}
                        onChange={(e) => handleCheckInChange(e.target.value)}
                        min={today}
                        className="input"
                        required
                    />
                </div>
                <div>
                    <label className="label text-navy-800">Trả phòng</label>
                    <input
                        type="date"
                        value={checkOut}
                        onChange={(e) => setCheckOut(e.target.value)}
                        min={checkIn || today}
                        className="input"
                        required
                    />
                </div>
                <div>
                    <label className="label text-navy-800">Số khách</label>
                    <input
                        type="number"
                        value={guests}
                        onChange={(e) => setGuests(Number(e.target.value))}
                        min={1}
                        max={20}
                        className="input"
                        required
                    />
                </div>
                <div>
                    <label className="label text-navy-800">Số phòng</label>
                    <input
                        type="number"
                        value={rooms}
                        onChange={(e) => setRooms(Number(e.target.value))}
                        min={1}
                        max={10}
                        className="input"
                        required
                    />
                </div>
                <div className="flex items-end">
                    <button type="submit" className="btn-primary btn-lg w-full">
                        <svg className="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
                        </svg>
                        Tìm phòng
                    </button>
                </div>
            </div>
        </form>
    );
}
