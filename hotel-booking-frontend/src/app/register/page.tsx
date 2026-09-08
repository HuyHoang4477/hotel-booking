"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { FormEvent, useState } from "react";
import { LoadingSpinner } from "@/components/LoadingSpinner";

interface FieldErrors {
    [key: string]: string;
}

export default function RegisterPage() {
    const router = useRouter();

    const [fullName, setFullName] = useState("");
    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [phone, setPhone] = useState("");
    const [error, setError] = useState("");
    const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
    const [loading, setLoading] = useState(false);

    const handleSubmit = async (e: FormEvent) => {
        e.preventDefault();
        setError("");
        setFieldErrors({});
        setLoading(true);

        try {
            const res = await fetch("/api/auth/register", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ fullName, email, password, phone: phone || undefined }),
            });

            const data = await res.json();

            if (!res.ok) {
                if (data.fieldErrors) {
                    const errs: FieldErrors = {};
                    data.fieldErrors.forEach((fe: { field: string; message: string }) => {
                        errs[fe.field] = fe.message;
                    });
                    setFieldErrors(errs);
                }
                setError(data.message || "Đăng ký thất bại");
                return;
            }

            router.push(`/verify-otp?email=${encodeURIComponent(email)}`);
        } catch {
            setError("Không thể kết nối đến server");
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="flex min-h-[80vh] items-center justify-center px-4 py-10">
            <div className="w-full max-w-md animate-fade-in-up">
                {/* Header */}
                <div className="text-center">
                    <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br from-brand-400 to-brand-600 shadow-glow">
                        <svg className="h-7 w-7 text-white" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M18 9v3m0 0v3m0-3h3m-3 0h-3m-2-5a4 4 0 11-8 0 4 4 0 018 0zM3 20a6 6 0 0112 0v1H3v-1z" />
                        </svg>
                    </div>
                    <h1 className="mt-4 font-heading text-3xl font-bold text-navy-900">Tạo tài khoản</h1>
                    <p className="mt-2 text-gray-500">Đăng ký miễn phí để đặt phòng</p>
                </div>

                {/* Form */}
                <form onSubmit={handleSubmit} className="mt-8 space-y-5">
                    {error && (
                        <div className="animate-scale-in rounded-xl border border-danger-500/20 bg-danger-50 px-4 py-3 text-sm text-danger-600">
                            {error}
                        </div>
                    )}

                    <div>
                        <label htmlFor="fullName" className="label">Họ tên</label>
                        <input
                            id="fullName"
                            type="text"
                            value={fullName}
                            onChange={(e) => setFullName(e.target.value)}
                            className={`input ${fieldErrors.fullName ? "input-error" : ""}`}
                            placeholder="Nguyễn Văn A"
                            required
                            autoFocus
                        />
                        {fieldErrors.fullName && <p className="mt-1 text-xs text-danger-600">{fieldErrors.fullName}</p>}
                    </div>

                    <div>
                        <label htmlFor="email" className="label">Email</label>
                        <input
                            id="email"
                            type="email"
                            value={email}
                            onChange={(e) => setEmail(e.target.value)}
                            className={`input ${fieldErrors.email ? "input-error" : ""}`}
                            placeholder="you@example.com"
                            required
                        />
                        {fieldErrors.email && <p className="mt-1 text-xs text-danger-600">{fieldErrors.email}</p>}
                    </div>

                    <div>
                        <label htmlFor="password" className="label">Mật khẩu</label>
                        <input
                            id="password"
                            type="password"
                            value={password}
                            onChange={(e) => setPassword(e.target.value)}
                            className={`input ${fieldErrors.password ? "input-error" : ""}`}
                            placeholder="Tối thiểu 8 ký tự"
                            required
                            minLength={8}
                        />
                        {fieldErrors.password && <p className="mt-1 text-xs text-danger-600">{fieldErrors.password}</p>}
                    </div>

                    <div>
                        <label htmlFor="phone" className="label">
                            Số điện thoại <span className="text-gray-400">(tuỳ chọn)</span>
                        </label>
                        <input
                            id="phone"
                            type="tel"
                            value={phone}
                            onChange={(e) => setPhone(e.target.value)}
                            className={`input ${fieldErrors.phone ? "input-error" : ""}`}
                            placeholder="0901234567"
                        />
                        {fieldErrors.phone && <p className="mt-1 text-xs text-danger-600">{fieldErrors.phone}</p>}
                    </div>

                    <button type="submit" disabled={loading} className="btn-primary btn-lg w-full">
                        {loading ? <LoadingSpinner size="sm" /> : "Đăng ký"}
                    </button>
                </form>

                <p className="mt-6 text-center text-sm text-gray-500">
                    Đã có tài khoản?{" "}
                    <Link href="/login" className="font-semibold text-brand-500 hover:text-brand-600 transition-colors">
                        Đăng nhập
                    </Link>
                </p>
            </div>
        </div>
    );
}
