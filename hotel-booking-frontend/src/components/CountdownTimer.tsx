"use client";

import { useEffect, useState } from "react";

interface CountdownTimerProps {
    expiresAt: string; // ISO instant
    onExpired?: () => void;
    className?: string;
}

export function CountdownTimer({ expiresAt, onExpired, className = "" }: CountdownTimerProps) {
    const [remainingSeconds, setRemainingSeconds] = useState(() => {
        return Math.max(0, Math.floor((new Date(expiresAt).getTime() - Date.now()) / 1000));
    });

    useEffect(() => {
        if (remainingSeconds <= 0) {
            onExpired?.();
            return;
        }

        const timer = setInterval(() => {
            const remaining = Math.max(0, Math.floor((new Date(expiresAt).getTime() - Date.now()) / 1000));
            setRemainingSeconds(remaining);
            if (remaining <= 0) {
                clearInterval(timer);
                onExpired?.();
            }
        }, 1000);

        return () => clearInterval(timer);
    }, [expiresAt, onExpired, remainingSeconds]);

    const minutes = Math.floor(remainingSeconds / 60);
    const seconds = remainingSeconds % 60;
    const isUrgent = remainingSeconds < 120; // < 2 minutes

    if (remainingSeconds <= 0) {
        return <span className={`text-danger-600 font-semibold ${className}`}>Đã hết hạn</span>;
    }

    return (
        <div className={`flex items-center gap-2 ${className}`}>
            <div className={`flex items-center gap-1 font-mono text-lg font-bold ${isUrgent ? "text-danger-600" : "text-navy-800"}`}>
                <span className={`rounded-lg px-2 py-1 ${isUrgent ? "bg-danger-50" : "bg-navy-50"}`}>
                    {String(minutes).padStart(2, "0")}
                </span>
                <span className={isUrgent ? "animate-pulse-soft" : ""}>:</span>
                <span className={`rounded-lg px-2 py-1 ${isUrgent ? "bg-danger-50" : "bg-navy-50"}`}>
                    {String(seconds).padStart(2, "0")}
                </span>
            </div>
            <span className="text-sm text-gray-500">còn lại</span>
        </div>
    );
}
