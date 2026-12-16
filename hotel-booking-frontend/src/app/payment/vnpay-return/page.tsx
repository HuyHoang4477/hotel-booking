"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { Suspense, useEffect, useMemo, useState } from "react";
import type { BookingResponse } from "@/lib/api/types";
import { useAuth } from "@/lib/auth/AuthContext";
import { BookingStatusBadge } from "@/components/BookingStatusBadge";
import { LoadingSpinner, PageLoading } from "@/components/LoadingSpinner";

const VNPAY_RESPONSE_MESSAGES: Record<string, string> = {
    "00": "Giao dịch đã được ghi nhận thành công trên cổng thanh toán VNPay.",
    "07": "Trừ tiền thành công nhưng giao dịch bị nghi ngờ. Vui lòng liên hệ hỗ trợ.",
    "09": "Thẻ/Tài khoản chưa đăng ký dịch vụ InternetBanking tại ngân hàng.",
    "10": "Khách hàng xác thực thông tin thẻ/tài khoản không đúng quá 3 lần.",
    "11": "Đã hết hạn chờ thanh toán. Vui lòng thực hiện lại giao dịch.",
    "12": "Thẻ/Tài khoản của khách hàng bị khóa.",
    "13": "Nhập sai mật khẩu xác thực giao dịch (OTP).",
    "24": "Khách hàng đã huỷ giao dịch thanh toán.",
    "51": "Tài khoản không đủ số dư để thực hiện giao dịch.",
    "65": "Tài khoản đã vượt quá hạn mức giao dịch trong ngày.",
    "75": "Ngân hàng thanh toán đang bảo trì.",
    "79": "Nhập sai mật khẩu thanh toán quá số lần quy định.",
};

function formatPrice(amount: number) {
    return new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(amount);
}

function formatVnpPayDate(raw: string) {
    if (!/^\d{14}$/.test(raw)) return raw;
    const yyyy = raw.slice(0, 4);
    const mm = raw.slice(4, 6);
    const dd = raw.slice(6, 8);
    const hh = raw.slice(8, 10);
    const mi = raw.slice(10, 12);
    const ss = raw.slice(12, 14);
    return `${dd}/${mm}/${yyyy} ${hh}:${mi}:${ss}`;
}

function extractBookingCode(txnRef: string) {
    const lastDash = txnRef.lastIndexOf("-");
    if (lastDash <= 0) return txnRef;
    const suffix = txnRef.slice(lastDash + 1);
    return /^\d+$/.test(suffix) ? txnRef.slice(0, lastDash) : txnRef;
}

function VnpayReturnContent() {
    const searchParams = useSearchParams();
    const { user, loading: authLoading } = useAuth();

    const responseCode = searchParams.get("vnp_ResponseCode") || "";
    const txnRef = searchParams.get("vnp_TxnRef") || "";
    const rawAmount = searchParams.get("vnp_Amount") || "";
    const transactionNo = searchParams.get("vnp_TransactionNo") || "";
    const bankCode = searchParams.get("vnp_BankCode") || "";
    const payDate = searchParams.get("vnp_PayDate") || "";

    const isGatewaySuccess = responseCode === "00";
    const parsedAmount = /^\d+$/.test(rawAmount) ? Number(rawAmount) / 100 : null;
    const bookingCode = useMemo(() => (txnRef ? extractBookingCode(txnRef) : ""), [txnRef]);

    const [booking, setBooking] = useState<BookingResponse | null>(null);
    const [checkingServer, setCheckingServer] = useState(false);

    // Poll server-confirmed booking status (source of truth is VNPay IPN, never browser query params)
    useEffect(() => {
        if (authLoading || !user || user.role !== "ROLE_GUEST" || !bookingCode) return;

        let active = true;
        let attempts = 0;
        const maxAttempts = 8;

        const syncStatus = async () => {
            if (!active) return;
            setCheckingServer(true);
            try {
                const res = await fetch("/api/bookings/me", { cache: "no-store" });
                if (!res.ok) return;
                const list: BookingResponse[] = await res.json();
                const matched = list.find((b) => b.code === bookingCode) ?? null;
                if (active && matched) {
                    setBooking(matched);
                    if (matched.status !== "PENDING_PAYMENT") {
                        clearInterval(intervalId);
                    }
                }
            } catch {
                // Ignore transient errors while polling
            } finally {
                if (active) setCheckingServer(false);
            }
        };

        void syncStatus();
        const intervalId = setInterval(() => {
            attempts += 1;
            if (attempts >= maxAttempts) {
                clearInterval(intervalId);
                return;
            }
            void syncStatus();
        }, 3000);

        return () => {
            active = false;
            clearInterval(intervalId);
        };
    }, [authLoading, user, bookingCode]);

    if (!responseCode && !txnRef) {
        return (
            <div className="page-container py-16">
                <div className="card-static mx-auto max-w-lg p-8 text-center">
                    <h1 className="font-heading text-2xl font-bold text-navy-900">Không có thông tin giao dịch</h1>
                    <p className="mt-2 text-sm text-gray-500">
                        Liên kết trả về từ VNPay thiếu tham số giao dịch. Bạn có thể kiểm tra trạng thái trong danh sách đơn đặt phòng.
                    </p>
                    <div className="mt-6 flex justify-center gap-3">
                        <Link href="/account/bookings" className="btn-primary">
                            Đơn đặt phòng của tôi
                        </Link>
                        <Link href="/" className="btn-secondary">
                            Về trang chủ
                        </Link>
                    </div>
                </div>
            </div>
        );
    }

    const displayConfirmed = booking?.status === "CONFIRMED";
    const statusDescription =
        VNPAY_RESPONSE_MESSAGES[responseCode] ||
        `Giao dịch không thành công (mã phản hồi VNPay: ${responseCode || "không xác định"}).`;

    return (
        <div className="page-container py-12">
            <div className="card-static mx-auto max-w-xl overflow-hidden">
                {/* Banner */}
                <div
                    className={`px-8 py-8 text-center ${
                        displayConfirmed || isGatewaySuccess
                            ? "bg-gradient-to-br from-navy-900 to-navy-800 text-white"
                            : "bg-danger-50 text-danger-600"
                    }`}
                >
                    <div
                        className={`mx-auto flex h-16 w-16 items-center justify-center rounded-full ${
                            displayConfirmed || isGatewaySuccess
                                ? "bg-success-500/20 text-success-500"
                                : "bg-danger-500/15 text-danger-600"
                        }`}
                    >
                        {displayConfirmed || isGatewaySuccess ? (
                            <svg className="h-9 w-9" fill="none" viewBox="0 0 24 24" stroke="currentColor" aria-hidden="true">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2.5} d="M5 13l4 4L19 7" />
                            </svg>
                        ) : (
                            <svg className="h-9 w-9" fill="none" viewBox="0 0 24 24" stroke="currentColor" aria-hidden="true">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2.5} d="M6 18L18 6M6 6l12 12" />
                            </svg>
                        )}
                    </div>

                    <h1
                        className={`mt-4 font-heading text-2xl font-bold ${
                            displayConfirmed || isGatewaySuccess ? "text-white" : "text-navy-900"
                        }`}
                    >
                        {displayConfirmed
                            ? "Đặt phòng đã được xác nhận!"
                            : isGatewaySuccess
                              ? "Đã nhận phản hồi thanh toán VNPay"
                              : "Thanh toán chưa hoàn tất"}
                    </h1>
                    <p
                        className={`mt-2 text-sm ${
                            displayConfirmed || isGatewaySuccess ? "text-navy-200" : "text-danger-600"
                        }`}
                    >
                        {statusDescription}
                    </p>
                </div>

                {/* Details */}
                <div className="p-8 space-y-6">
                    {/* Server verification notice */}
                    <div
                        role="status"
                        aria-live="polite"
                        className="rounded-xl border border-gray-200 bg-gray-50 p-4 text-sm text-gray-700"
                    >
                        <div className="flex items-center justify-between gap-3">
                            <span className="font-medium text-navy-900">Trạng thái chính thức từ máy chủ:</span>
                            {booking ? (
                                <BookingStatusBadge status={booking.status} />
                            ) : checkingServer ? (
                                <span className="inline-flex items-center gap-2 text-xs text-gray-500">
                                    <LoadingSpinner size="sm" /> Đang đối chiếu IPN...
                                </span>
                            ) : (
                                <span className="badge-neutral">Chưa đồng bộ</span>
                            )}
                        </div>
                        <p className="mt-2 text-xs text-gray-500">
                            Lưu ý bảo mật: Kết quả hiển thị từ trình duyệt chỉ mang tính tạm thời. Hệ thống chỉ chốt đơn khi máy chủ nhận và xác thực chữ ký IPN hợp lệ từ VNPay.
                        </p>
                    </div>

                    {/* Transaction summary */}
                    <dl className="divide-y divide-gray-100 text-sm">
                        {bookingCode && (
                            <div className="flex justify-between py-3">
                                <dt className="text-gray-500">Mã đặt phòng</dt>
                                <dd className="font-mono font-semibold text-navy-900">{bookingCode}</dd>
                            </div>
                        )}
                        {txnRef && (
                            <div className="flex justify-between py-3">
                                <dt className="text-gray-500">Mã tham chiếu giao dịch</dt>
                                <dd className="font-mono text-gray-700">{txnRef}</dd>
                            </div>
                        )}
                        {parsedAmount !== null && (
                            <div className="flex justify-between py-3">
                                <dt className="text-gray-500">Số tiền</dt>
                                <dd className="font-bold text-brand-600">{formatPrice(parsedAmount)}</dd>
                            </div>
                        )}
                        {transactionNo && (
                            <div className="flex justify-between py-3">
                                <dt className="text-gray-500">Mã giao dịch VNPay</dt>
                                <dd className="font-mono text-gray-700">{transactionNo}</dd>
                            </div>
                        )}
                        {bankCode && (
                            <div className="flex justify-between py-3">
                                <dt className="text-gray-500">Ngân hàng</dt>
                                <dd className="font-medium text-gray-700">{bankCode}</dd>
                            </div>
                        )}
                        {payDate && (
                            <div className="flex justify-between py-3">
                                <dt className="text-gray-500">Thời gian thanh toán</dt>
                                <dd className="text-gray-700">{formatVnpPayDate(payDate)}</dd>
                            </div>
                        )}
                    </dl>

                    {/* Actions */}
                    <div className="flex flex-wrap gap-3 pt-2">
                        <Link href="/account/bookings" className="btn-primary flex-1 text-center">
                            Xem đơn đặt phòng
                        </Link>
                        {booking && booking.status === "PENDING_PAYMENT" && (
                            <Link href={`/book/${booking.id}/payment`} className="btn-secondary flex-1 text-center">
                                Thanh toán lại
                            </Link>
                        )}
                        <Link href="/" className="btn-ghost">
                            Trang chủ
                        </Link>
                    </div>
                </div>
            </div>
        </div>
    );
}

export default function VnpayReturnPage() {
    return (
        <Suspense fallback={<PageLoading />}>
            <VnpayReturnContent />
        </Suspense>
    );
}
