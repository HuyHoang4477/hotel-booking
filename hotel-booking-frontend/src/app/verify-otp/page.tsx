"use client";

import { useRouter, useSearchParams } from "next/navigation";
import { FormEvent, useEffect, useRef, useState, Suspense } from "react";
import { LoadingSpinner, PageLoading } from "@/components/LoadingSpinner";
import Link from "next/link";

function VerifyOtpContent() {
    const router = useRouter();
    const searchParams = useSearchParams();
    const email = searchParams.get("email") || "";

    const [otp, setOtp] = useState(["", "", "", "", "", ""]);
    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");
    const [loading, setLoading] = useState(false);
    const [resending, setResending] = useState(false);
    const [cooldown, setCooldown] = useState(0);
    const inputRefs = useRef<(HTMLInputElement | null)[]>([]);

    useEffect(() => {
        if (cooldown <= 0) return;
        const timer = setInterval(() => setCooldown((c) => c - 1), 1000);
        return () => clearInterval(timer);
    }, [cooldown]);

    const handleChange = (index: number, value: string) => {
        if (!/^\d*$/.test(value)) return;
        const newOtp = [...otp];
        newOtp[index] = value.slice(-1);
        setOtp(newOtp);
        if (value && index < 5) {
            inputRefs.current[index + 1]?.focus();
        }
    };

    const handleKeyDown = (index: number, e: React.KeyboardEvent) => {
        if (e.key === "Backspace" && !otp[index] && index > 0) {
            inputRefs.current[index - 1]?.focus();
        }
    };

    const handlePaste = (e: React.ClipboardEvent) => {
        e.preventDefault();
        const pasted = e.clipboardData.getData("text").replace(/\D/g, "").slice(0, 6);
        const newOtp = [...otp];
        for (let i = 0; i < pasted.length; i++) {
            newOtp[i] = pasted[i];
        }
        setOtp(newOtp);
        inputRefs.current[Math.min(pasted.length, 5)]?.focus();
    };

    const handleSubmit = async (e: FormEvent) => {
        e.preventDefault();
        const otpCode = otp.join("");
        if (otpCode.length !== 6) {
            setError("Vui lòng nhập đủ 6 chữ số OTP");
            return;
        }

        setError("");
        setLoading(true);

        try {
            const res = await fetch("/api/auth/otp/verify", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ email, otpCode }),
            });

            const data = await res.json();
            if (!res.ok) {
                setError(data.message || "Xác thực thất bại");
                return;
            }

            setSuccess("Xác thực thành công! Đang chuyển đến trang đăng nhập...");
            setTimeout(() => router.push("/login"), 2000);
        } catch {
            setError("Không thể kết nối đến server");
        } finally {
            setLoading(false);
        }
    };

    const handleResend = async () => {
        if (cooldown > 0) return;
        setResending(true);
        setError("");

        try {
            const res = await fetch("/api/auth/otp/send", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ email }),
            });

            const data = await res.json().catch(() => ({}));
            if (res.ok) {
                setCooldown(60);
                setSuccess("Đã gửi lại mã OTP. Vui lòng kiểm tra email.");
                setTimeout(() => setSuccess(""), 3000);
            } else {
                setError(data?.message || "Không thể gửi lại mã OTP");
            }
        } catch {
            setError("Không thể gửi lại mã OTP");
        } finally {
            setResending(false);
        }
    };

    if (!email) {
        return (
            <div className="flex min-h-[80vh] items-center justify-center px-4">
                <div className="text-center">
                    <p className="text-gray-500">Thiếu thông tin email.</p>
                    <Link href="/register" className="btn-primary mt-4 inline-block">Quay lại đăng ký</Link>
                </div>
            </div>
        );
    }

    return (
        <div className="flex min-h-[80vh] items-center justify-center px-4">
            <div className="w-full max-w-md animate-fade-in-up">
                {/* Header */}
                <div className="text-center">
                    <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br from-brand-400 to-brand-600 shadow-glow">
                        <svg className="h-7 w-7 text-white" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M3 8l7.89 5.26a2 2 0 002.22 0L21 8M5 19h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v10a2 2 0 002 2z" />
                        </svg>
                    </div>
                    <h1 className="mt-4 font-heading text-3xl font-bold text-navy-900">Xác thực OTP</h1>
                    <p className="mt-2 text-gray-500">
                        Mã xác thực đã được gửi đến <strong className="text-navy-800">{email}</strong>
                    </p>
                </div>

                {/* OTP Form */}
                <form onSubmit={handleSubmit} className="mt-8">
                    {error && (
                        <div className="animate-scale-in mb-5 rounded-xl border border-danger-500/20 bg-danger-50 px-4 py-3 text-sm text-danger-600">
                            {error}
                        </div>
                    )}
                    {success && (
                        <div className="animate-scale-in mb-5 rounded-xl border border-success-500/20 bg-success-50 px-4 py-3 text-sm text-success-600">
                            {success}
                        </div>
                    )}

                    {/* OTP inputs */}
                    <div className="flex justify-center gap-3" onPaste={handlePaste}>
                        {otp.map((digit, i) => (
                            <input
                                key={i}
                                ref={(el) => { inputRefs.current[i] = el; }}
                                type="text"
                                inputMode="numeric"
                                maxLength={1}
                                value={digit}
                                onChange={(e) => handleChange(i, e.target.value)}
                                onKeyDown={(e) => handleKeyDown(i, e)}
                                className="h-14 w-12 rounded-xl border border-gray-200 bg-white text-center text-2xl font-bold text-navy-900 outline-none transition-all focus:border-brand-400 focus:ring-2 focus:ring-brand-400/20"
                                autoFocus={i === 0}
                            />
                        ))}
                    </div>

                    <button type="submit" disabled={loading} className="btn-primary btn-lg mt-6 w-full">
                        {loading ? <LoadingSpinner size="sm" /> : "Xác nhận"}
                    </button>
                </form>

                <div className="mt-6 text-center">
                    <button
                        onClick={handleResend}
                        disabled={resending || cooldown > 0}
                        className="text-sm font-medium text-brand-500 hover:text-brand-600 disabled:text-gray-400 transition-colors"
                    >
                        {resending
                            ? "Đang gửi..."
                            : cooldown > 0
                              ? `Gửi lại sau ${cooldown}s`
                              : "Gửi lại mã OTP"
                        }
                    </button>
                </div>
            </div>
        </div>
    );
}

export default function VerifyOtpPage() {
    return (
        <Suspense fallback={<PageLoading />}>
            <VerifyOtpContent />
        </Suspense>
    );
}

