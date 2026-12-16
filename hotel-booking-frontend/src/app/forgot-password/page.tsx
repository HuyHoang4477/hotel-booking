"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { FormEvent, useEffect, useRef, useState } from "react";
import { authApi } from "@/lib/api/endpoints";
import { ApiError } from "@/lib/api/client";
import { LoadingSpinner } from "@/components/LoadingSpinner";

export default function ForgotPasswordPage() {
    const router = useRouter();

    const [step, setStep] = useState<1 | 2>(1);
    const [email, setEmail] = useState("");
    const [otpCode, setOtpCode] = useState("");
    const [newPassword, setNewPassword] = useState("");
    const [confirmPassword, setConfirmPassword] = useState("");
    const [showNewPassword, setShowNewPassword] = useState(false);

    const [loading, setLoading] = useState(false);
    const [resending, setResending] = useState(false);
    const [cooldown, setCooldown] = useState(0);
    const [error, setError] = useState("");
    const [statusMessage, setStatusMessage] = useState("");
    const [confirmError, setConfirmError] = useState("");

    const step2HeadingRef = useRef<HTMLHeadingElement | null>(null);
    const emailInputRef = useRef<HTMLInputElement | null>(null);
    const confirmInputRef = useRef<HTMLInputElement | null>(null);

    useEffect(() => {
        if (cooldown <= 0) return;
        const timer = setInterval(() => setCooldown((c) => Math.max(0, c - 1)), 1000);
        return () => clearInterval(timer);
    }, [cooldown]);

    useEffect(() => {
        if (step === 2) {
            step2HeadingRef.current?.focus();
        }
    }, [step]);

    const handleRequestOtp = async (e: FormEvent) => {
        e.preventDefault();
        setError("");
        setStatusMessage("");
        setLoading(true);

        try {
            const res = await authApi.forgotPassword({ email: email.trim() });
            setStatusMessage(res.message);
            setCooldown(60);
            setStep(2);
        } catch (err) {
            setError(err instanceof ApiError ? err.message : "Không thể gửi yêu cầu đặt lại mật khẩu");
            emailInputRef.current?.focus();
        } finally {
            setLoading(false);
        }
    };

    const handleResendOtp = async () => {
        if (cooldown > 0 || resending) return;
        setError("");
        setStatusMessage("");
        setResending(true);

        try {
            const res = await authApi.forgotPassword({ email: email.trim() });
            setStatusMessage(res.message);
            setCooldown(60);
        } catch (err) {
            setError(err instanceof ApiError ? err.message : "Không thể gửi lại mã OTP");
        } finally {
            setResending(false);
        }
    };

    const validateConfirmPassword = (confirmVal: string, passwordVal: string) => {
        if (confirmVal && confirmVal !== passwordVal) {
            setConfirmError("Mật khẩu xác nhận không khớp với mật khẩu mới.");
            return false;
        }
        setConfirmError("");
        return true;
    };

    const handleResetPassword = async (e: FormEvent) => {
        e.preventDefault();
        setError("");
        setStatusMessage("");

        if (!validateConfirmPassword(confirmPassword, newPassword) || confirmPassword !== newPassword) {
            setConfirmError("Mật khẩu xác nhận không khớp với mật khẩu mới.");
            confirmInputRef.current?.focus();
            return;
        }

        setLoading(true);
        try {
            const res = await authApi.resetPassword({
                email: email.trim(),
                otpCode: otpCode.trim(),
                newPassword,
            });
            setStatusMessage(`${res.message}. Đang chuyển tới trang đăng nhập...`);
            setTimeout(() => router.push("/login"), 1800);
        } catch (err) {
            setError(err instanceof ApiError ? err.message : "Đặt lại mật khẩu thất bại");
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="flex min-h-[80vh] items-center justify-center px-4 py-12">
            <div className="w-full max-w-md animate-fade-in-up">
                {/* Header */}
                <div className="text-center">
                    <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br from-brand-400 to-brand-600 shadow-glow">
                        <svg className="h-7 w-7 text-white" fill="none" viewBox="0 0 24 24" stroke="currentColor" aria-hidden="true">
                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 15v2m-6 4h12a2 2 0 002-2v-6a2 2 0 00-2-2H6a2 2 0 00-2 2v6a2 2 0 002 2zm10-10V7a4 4 0 00-8 0v4h8z" />
                        </svg>
                    </div>
                    <h1 className="mt-4 font-heading text-3xl font-bold text-navy-900">Quên mật khẩu</h1>
                    <p className="mt-2 text-sm text-gray-500">
                        {step === 1
                            ? "Nhập email đã đăng ký để nhận mã OTP đặt lại mật khẩu"
                            : "Nhập mã OTP 6 chữ số từ email và đặt mật khẩu mới"}
                    </p>
                </div>

                {/* Progress indicator */}
                <nav aria-label="Tiến trình đặt lại mật khẩu" className="mt-6">
                    <ol className="flex items-center justify-center gap-3 text-xs font-medium">
                        <li
                            aria-current={step === 1 ? "step" : undefined}
                            className={`rounded-full px-3 py-1 ${
                                step === 1 ? "bg-navy-900 text-white" : "bg-success-50 text-success-600"
                            }`}
                        >
                            1. Nhập email
                        </li>
                        <li aria-hidden="true" className="text-gray-300">→</li>
                        <li
                            aria-current={step === 2 ? "step" : undefined}
                            className={`rounded-full px-3 py-1 ${
                                step === 2 ? "bg-navy-900 text-white" : "bg-gray-100 text-gray-500"
                            }`}
                        >
                            2. Xác thực &amp; Mật khẩu mới
                        </li>
                    </ol>
                </nav>

                {/* Status / Error live regions */}
                {error && (
                    <div role="alert" className="mt-6 rounded-xl border border-danger-500/20 bg-danger-50 px-4 py-3 text-sm text-danger-600">
                        {error}
                    </div>
                )}
                {statusMessage && (
                    <div role="status" aria-live="polite" className="mt-6 rounded-xl border border-success-500/20 bg-success-50 px-4 py-3 text-sm text-success-600">
                        {statusMessage}
                    </div>
                )}

                {step === 1 ? (
                    <form onSubmit={handleRequestOtp} method="post" className="mt-6 space-y-5">
                        <div>
                            <label htmlFor="reset-email" className="label">
                                Email tài khoản <span aria-hidden="true" className="text-danger-500">*</span>
                            </label>
                            <span id="reset-email-hint" className="mb-1.5 block text-xs text-gray-500">
                                Định dạng: you@example.com
                            </span>
                            <input
                                ref={emailInputRef}
                                id="reset-email"
                                name="email"
                                type="email"
                                value={email}
                                onChange={(e) => setEmail(e.target.value)}
                                className="input"
                                placeholder="you@example.com"
                                autoComplete="email"
                                autoCorrect="off"
                                autoCapitalize="none"
                                spellCheck={false}
                                enterKeyHint="next"
                                aria-describedby="reset-email-hint"
                                aria-invalid="false"
                                required
                                autoFocus
                            />
                        </div>

                        <button type="submit" disabled={loading} className="btn-primary btn-lg w-full">
                            {loading ? <LoadingSpinner size="sm" /> : "Gửi mã OTP"}
                        </button>
                    </form>
                ) : (
                    <form onSubmit={handleResetPassword} method="post" className="mt-6 space-y-5">
                        <h2
                            ref={step2HeadingRef}
                            tabIndex={-1}
                            className="text-sm font-medium text-gray-600 outline-none"
                        >
                            Email nhận OTP: <strong className="text-navy-900">{email}</strong>
                        </h2>

                        <div>
                            <label htmlFor="reset-otp" className="label">
                                Mã xác thực OTP <span aria-hidden="true" className="text-danger-500">*</span>
                            </label>
                            <span id="reset-otp-hint" className="mb-1.5 block text-xs text-gray-500">
                                Nhập 6 chữ số được gửi tới email (hiệu lực 5 phút).
                            </span>
                            <input
                                id="reset-otp"
                                name="otpCode"
                                type="text"
                                inputMode="numeric"
                                autoComplete="one-time-code"
                                autoCorrect="off"
                                autoCapitalize="none"
                                spellCheck={false}
                                pattern="\d{6}"
                                maxLength={6}
                                value={otpCode}
                                onChange={(e) => setOtpCode(e.target.value.replace(/\D/g, "").slice(0, 6))}
                                className="input font-mono text-lg tracking-[0.35em]"
                                placeholder="123456"
                                enterKeyHint="next"
                                aria-describedby="reset-otp-hint"
                                aria-invalid="false"
                                required
                            />
                        </div>

                        <div>
                            <label htmlFor="reset-new-password" className="label">
                                Mật khẩu mới <span aria-hidden="true" className="text-danger-500">*</span>
                            </label>
                            <span id="reset-password-hint" className="mb-1.5 block text-xs text-gray-500">
                                Tối thiểu 8 ký tự.
                            </span>
                            <div className="relative">
                                <input
                                    id="reset-new-password"
                                    name="newPassword"
                                    type={showNewPassword ? "text" : "password"}
                                    value={newPassword}
                                    onChange={(e) => {
                                        setNewPassword(e.target.value);
                                        if (confirmError) validateConfirmPassword(confirmPassword, e.target.value);
                                    }}
                                    className="input pr-11"
                                    placeholder="••••••••"
                                    autoComplete="new-password"
                                    minLength={8}
                                    maxLength={100}
                                    enterKeyHint="next"
                                    aria-describedby="reset-password-hint"
                                    aria-invalid="false"
                                    required
                                />
                                <button
                                    type="button"
                                    aria-pressed={showNewPassword}
                                    aria-label={showNewPassword ? "Ẩn mật khẩu mới" : "Hiển thị mật khẩu mới"}
                                    onClick={() => setShowNewPassword((v) => !v)}
                                    className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600"
                                >
                                    {showNewPassword ? "Ẩn" : "Hiện"}
                                </button>
                            </div>
                        </div>

                        <div>
                            <label htmlFor="reset-confirm-password" className="label">
                                Xác nhận mật khẩu mới <span aria-hidden="true" className="text-danger-500">*</span>
                            </label>
                            <input
                                ref={confirmInputRef}
                                id="reset-confirm-password"
                                name="confirmPassword"
                                type={showNewPassword ? "text" : "password"}
                                value={confirmPassword}
                                onChange={(e) => {
                                    setConfirmPassword(e.target.value);
                                    if (confirmError && e.target.value === newPassword) {
                                        setConfirmError("");
                                    }
                                }}
                                onBlur={() => validateConfirmPassword(confirmPassword, newPassword)}
                                className={`input ${confirmError ? "input-error" : ""}`}
                                placeholder="••••••••"
                                autoComplete="new-password"
                                minLength={8}
                                maxLength={100}
                                enterKeyHint="done"
                                aria-invalid={confirmError ? "true" : "false"}
                                aria-describedby={confirmError ? "reset-confirm-error" : undefined}
                                required
                            />
                            {confirmError && (
                                <p id="reset-confirm-error" className="mt-1.5 text-xs text-danger-600">
                                    {confirmError}
                                </p>
                            )}
                        </div>

                        <button type="submit" disabled={loading} className="btn-primary btn-lg w-full">
                            {loading ? <LoadingSpinner size="sm" /> : "Đặt lại mật khẩu"}
                        </button>

                        <div className="flex items-center justify-between pt-1 text-sm">
                            <button
                                type="button"
                                onClick={() => {
                                    setStep(1);
                                    setError("");
                                    setStatusMessage("");
                                }}
                                className="text-gray-500 hover:text-navy-900"
                            >
                                ← Đổi email
                            </button>
                            <button
                                type="button"
                                onClick={handleResendOtp}
                                disabled={resending || cooldown > 0}
                                className="font-medium text-brand-600 hover:text-brand-700 disabled:text-gray-400"
                            >
                                {resending
                                    ? "Đang gửi..."
                                    : cooldown > 0
                                      ? `Gửi lại OTP sau ${cooldown}s`
                                      : "Gửi lại mã OTP"}
                            </button>
                        </div>
                    </form>
                )}

                <p className="mt-6 text-center text-sm text-gray-500">
                    Đã nhớ mật khẩu?{" "}
                    <Link href="/login" className="font-semibold text-brand-500 hover:text-brand-600 transition-colors">
                        Quay lại đăng nhập
                    </Link>
                </p>
            </div>
        </div>
    );
}
