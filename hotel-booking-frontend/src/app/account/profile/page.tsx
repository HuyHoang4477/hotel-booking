"use client";

import Link from "next/link";
import { FormEvent, useEffect, useRef, useState } from "react";
import { authApi } from "@/lib/api/endpoints";
import { ApiError } from "@/lib/api/client";
import type { ProfileResponse } from "@/lib/api/types";
import { LoadingSpinner, PageLoading } from "@/components/LoadingSpinner";
import { useToast } from "@/components/Toast";

const ROLE_LABELS: Record<ProfileResponse["role"], string> = {
    ROLE_GUEST: "Khách hàng",
    ROLE_STAFF: "Nhân viên lễ tân",
    ROLE_ADMIN: "Quản trị viên",
};

const STATUS_LABELS: Record<ProfileResponse["status"], { label: string; className: string }> = {
    ACTIVE: { label: "Đang hoạt động", className: "badge-success" },
    UNVERIFIED: { label: "Chưa xác thực", className: "badge-warning" },
    LOCKED: { label: "Đã khóa", className: "badge-danger" },
};

export default function AccountProfilePage() {
    const { toast } = useToast();

    const [profile, setProfile] = useState<ProfileResponse | null>(null);
    const [loading, setLoading] = useState(true);
    const [loadError, setLoadError] = useState("");

    // Profile form state
    const [fullName, setFullName] = useState("");
    const [phone, setPhone] = useState("");
    const [savingProfile, setSavingProfile] = useState(false);
    const [profileMessage, setProfileMessage] = useState("");
    const [profileError, setProfileError] = useState("");

    // Change password form state
    const [currentPassword, setCurrentPassword] = useState("");
    const [newPassword, setNewPassword] = useState("");
    const [confirmPassword, setConfirmPassword] = useState("");
    const [showPasswords, setShowPasswords] = useState(false);
    const [savingPassword, setSavingPassword] = useState(false);
    const [passwordMessage, setPasswordMessage] = useState("");
    const [passwordError, setPasswordError] = useState("");
    const [confirmError, setConfirmError] = useState("");

    const confirmPasswordRef = useRef<HTMLInputElement | null>(null);

    useEffect(() => {
        let active = true;
        authApi
            .getProfile()
            .then((data) => {
                if (!active) return;
                setProfile(data);
                setFullName(data.fullName);
                setPhone(data.phone ?? "");
            })
            .catch((err) => {
                if (!active) return;
                setLoadError(err instanceof ApiError ? err.message : "Không thể tải hồ sơ cá nhân");
            })
            .finally(() => {
                if (active) setLoading(false);
            });
        return () => {
            active = false;
        };
    }, []);

    const handleSaveProfile = async (e: FormEvent) => {
        e.preventDefault();
        setProfileError("");
        setProfileMessage("");
        setSavingProfile(true);

        try {
            const updated = await authApi.updateProfile({
                fullName: fullName.trim(),
                phone: phone.trim(),
            });
            setProfile(updated);
            setFullName(updated.fullName);
            setPhone(updated.phone ?? "");
            setProfileMessage("Cập nhật thông tin cá nhân thành công.");
            toast("success", "Đã lưu thông tin cá nhân");
        } catch (err) {
            setProfileError(err instanceof ApiError ? err.message : "Cập nhật thông tin thất bại");
        } finally {
            setSavingProfile(false);
        }
    };

    const validateConfirmPassword = (confirmVal: string, newVal: string) => {
        if (confirmVal && confirmVal !== newVal) {
            setConfirmError("Mật khẩu xác nhận không khớp với mật khẩu mới.");
            return false;
        }
        setConfirmError("");
        return true;
    };

    const handleChangePassword = async (e: FormEvent) => {
        e.preventDefault();
        setPasswordError("");
        setPasswordMessage("");

        if (!validateConfirmPassword(confirmPassword, newPassword) || confirmPassword !== newPassword) {
            setConfirmError("Mật khẩu xác nhận không khớp với mật khẩu mới.");
            confirmPasswordRef.current?.focus();
            return;
        }

        setSavingPassword(true);
        try {
            const res = await authApi.changePassword({ currentPassword, newPassword });
            setCurrentPassword("");
            setNewPassword("");
            setConfirmPassword("");
            setConfirmError("");
            setPasswordMessage(res.message);
            toast("success", "Đổi mật khẩu thành công");
        } catch (err) {
            setPasswordError(err instanceof ApiError ? err.message : "Đổi mật khẩu thất bại");
        } finally {
            setSavingPassword(false);
        }
    };

    if (loading) return <PageLoading />;

    if (loadError || !profile) {
        return (
            <div className="page-container py-12">
                <div role="alert" className="card-static mx-auto max-w-lg p-8 text-center">
                    <h1 className="font-heading text-2xl font-bold text-navy-900">Không thể tải hồ sơ</h1>
                    <p className="mt-2 text-sm text-danger-600">{loadError || "Vui lòng thử lại sau."}</p>
                    <Link href="/" className="btn-primary mt-6 inline-flex">
                        Về trang chủ
                    </Link>
                </div>
            </div>
        );
    }

    const statusInfo = STATUS_LABELS[profile.status] ?? { label: profile.status, className: "badge-neutral" };

    return (
        <div className="page-container py-8">
            <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
                <div>
                    <h1 className="section-heading">Hồ sơ cá nhân</h1>
                    <p className="mt-2 text-sm text-gray-500">
                        Quản lý thông tin liên hệ và bảo mật mật khẩu cho tài khoản của bạn.
                    </p>
                </div>
                {profile.role === "ROLE_GUEST" && (
                    <Link href="/account/bookings" className="btn-secondary btn-sm">
                        Xem đơn đặt phòng
                    </Link>
                )}
            </div>

            {/* Account Summary Banner */}
            <section className="card-static mt-6 p-6">
                <div className="flex flex-wrap items-center gap-4">
                    <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br from-brand-400 to-brand-600 text-xl font-bold text-white shadow-sm">
                        {(profile.fullName?.[0] || profile.email[0]).toUpperCase()}
                    </div>
                    <div className="flex-1 min-w-[200px]">
                        <h2 className="font-heading text-xl font-bold text-navy-900">{profile.fullName}</h2>
                        <p className="text-sm text-gray-500">{profile.email}</p>
                    </div>
                    <div className="flex flex-wrap items-center gap-2">
                        <span className="badge-info">{ROLE_LABELS[profile.role]}</span>
                        <span className={statusInfo.className}>{statusInfo.label}</span>
                        {profile.assignedHotelName && (
                            <span className="badge-neutral">Khách sạn: {profile.assignedHotelName}</span>
                        )}
                    </div>
                </div>
            </section>

            <div className="mt-8 grid grid-cols-1 gap-8 lg:grid-cols-2">
                {/* Form 1: Profile Info */}
                <section className="card-static p-6">
                    <h2 id="profile-form-heading" className="font-heading text-xl font-bold text-navy-900">
                        Thông tin cá nhân
                    </h2>
                    <p className="mt-1 text-sm text-gray-500">
                        Cập nhật họ tên và số điện thoại liên hệ cho các đơn đặt phòng.
                    </p>

                    <form
                        aria-labelledby="profile-form-heading"
                        onSubmit={handleSaveProfile}
                        method="post"
                        className="mt-6 space-y-5"
                    >
                        {profileError && (
                            <div role="alert" className="rounded-xl border border-danger-500/20 bg-danger-50 px-4 py-3 text-sm text-danger-600">
                                {profileError}
                            </div>
                        )}
                        {profileMessage && (
                            <div role="status" aria-live="polite" className="rounded-xl border border-success-500/20 bg-success-50 px-4 py-3 text-sm text-success-600">
                                {profileMessage}
                            </div>
                        )}

                        <div>
                            <label htmlFor="profile-email" className="label">Email đăng nhập</label>
                            <input
                                id="profile-email"
                                type="email"
                                value={profile.email}
                                disabled
                                className="input bg-gray-100 text-gray-500 cursor-not-allowed"
                            />
                        </div>

                        <div>
                            <label htmlFor="profile-fullname" className="label">
                                Họ và tên <span aria-hidden="true" className="text-danger-500">*</span>
                            </label>
                            <input
                                id="profile-fullname"
                                name="fullName"
                                type="text"
                                value={fullName}
                                onChange={(e) => setFullName(e.target.value)}
                                className="input"
                                autoComplete="name"
                                maxLength={150}
                                enterKeyHint="next"
                                aria-invalid="false"
                                required
                            />
                        </div>

                        <div>
                            <label htmlFor="profile-phone" className="label">Số điện thoại</label>
                            <span id="profile-phone-hint" className="mb-1.5 block text-xs text-gray-500">
                                Từ 8 đến 15 ký tự số (ví dụ: 0901234567). Có thể bỏ trống.
                            </span>
                            <input
                                id="profile-phone"
                                name="phone"
                                type="tel"
                                inputMode="tel"
                                value={phone}
                                onChange={(e) => setPhone(e.target.value)}
                                className="input"
                                placeholder="0901234567"
                                autoComplete="tel"
                                pattern="^$|^[0-9+ ]{8,15}$"
                                enterKeyHint="done"
                                aria-describedby="profile-phone-hint"
                                aria-invalid="false"
                            />
                        </div>

                        <button type="submit" disabled={savingProfile} className="btn-primary w-full">
                            {savingProfile ? <LoadingSpinner size="sm" /> : "Lưu thay đổi"}
                        </button>
                    </form>
                </section>

                {/* Form 2: Change Password */}
                <section className="card-static p-6">
                    <div className="flex items-start justify-between gap-4">
                        <div>
                            <h2 id="password-form-heading" className="font-heading text-xl font-bold text-navy-900">
                                Đổi mật khẩu
                            </h2>
                            <p className="mt-1 text-sm text-gray-500">
                                Nên sử dụng mật khẩu mạnh và không dùng chung với dịch vụ khác.
                            </p>
                        </div>
                        <button
                            type="button"
                            aria-pressed={showPasswords}
                            onClick={() => setShowPasswords((v) => !v)}
                            className="btn-ghost btn-sm shrink-0"
                        >
                            {showPasswords ? "Ẩn mật khẩu" : "Hiện mật khẩu"}
                        </button>
                    </div>

                    <form
                        aria-labelledby="password-form-heading"
                        onSubmit={handleChangePassword}
                        method="post"
                        className="mt-6 space-y-5"
                    >
                        {passwordError && (
                            <div role="alert" className="rounded-xl border border-danger-500/20 bg-danger-50 px-4 py-3 text-sm text-danger-600">
                                {passwordError}
                            </div>
                        )}
                        {passwordMessage && (
                            <div role="status" aria-live="polite" className="rounded-xl border border-success-500/20 bg-success-50 px-4 py-3 text-sm text-success-600">
                                {passwordMessage}
                            </div>
                        )}

                        <div>
                            <label htmlFor="current-password" className="label">
                                Mật khẩu hiện tại <span aria-hidden="true" className="text-danger-500">*</span>
                            </label>
                            <input
                                id="current-password"
                                name="currentPassword"
                                type={showPasswords ? "text" : "password"}
                                value={currentPassword}
                                onChange={(e) => setCurrentPassword(e.target.value)}
                                className="input"
                                placeholder="••••••••"
                                autoComplete="current-password"
                                enterKeyHint="next"
                                aria-invalid="false"
                                required
                            />
                        </div>

                        <div>
                            <label htmlFor="new-password" className="label">
                                Mật khẩu mới <span aria-hidden="true" className="text-danger-500">*</span>
                            </label>
                            <span id="new-password-hint" className="mb-1.5 block text-xs text-gray-500">
                                Tối thiểu 8 ký tự.
                            </span>
                            <input
                                id="new-password"
                                name="newPassword"
                                type={showPasswords ? "text" : "password"}
                                value={newPassword}
                                onChange={(e) => {
                                    setNewPassword(e.target.value);
                                    if (confirmError) validateConfirmPassword(confirmPassword, e.target.value);
                                }}
                                className="input"
                                placeholder="••••••••"
                                autoComplete="new-password"
                                minLength={8}
                                maxLength={100}
                                enterKeyHint="next"
                                aria-describedby="new-password-hint"
                                aria-invalid="false"
                                required
                            />
                        </div>

                        <div>
                            <label htmlFor="confirm-new-password" className="label">
                                Xác nhận mật khẩu mới <span aria-hidden="true" className="text-danger-500">*</span>
                            </label>
                            <input
                                ref={confirmPasswordRef}
                                id="confirm-new-password"
                                name="confirmPassword"
                                type={showPasswords ? "text" : "password"}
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
                                aria-describedby={confirmError ? "confirm-new-password-error" : undefined}
                                required
                            />
                            {confirmError && (
                                <p id="confirm-new-password-error" className="mt-1.5 text-xs text-danger-600">
                                    {confirmError}
                                </p>
                            )}
                        </div>

                        <button type="submit" disabled={savingPassword} className="btn-primary w-full">
                            {savingPassword ? <LoadingSpinner size="sm" /> : "Cập nhật mật khẩu"}
                        </button>
                    </form>
                </section>
            </div>
        </div>
    );
}
