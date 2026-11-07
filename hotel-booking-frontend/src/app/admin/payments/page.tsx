"use client";

import { useEffect, useState } from "react";
import { adminPaymentApi } from "@/lib/api/endpoints";
import type { PaymentResponse } from "@/lib/api/types";

const METHOD_LABELS: Record<string, string> = { VNPAY: "VNPay", MOMO: "MoMo", CASH: "Tiền mặt" };
const STATUS_BADGE: Record<string, string> = { PENDING: "badge-warning", SUCCESS: "badge-success", FAILED: "badge-danger", REFUNDED: "badge-info" };
const STATUS_LABELS: Record<string, string> = { PENDING: "Chờ xử lý", SUCCESS: "Thành công", FAILED: "Thất bại", REFUNDED: "Hoàn tiền" };

export default function AdminPaymentsPage() {
    const [payments, setPayments] = useState<PaymentResponse[]>([]);
    const [loading, setLoading] = useState(true);

    const token = ""; // HttpOnly session is attached by the Next.js API proxy.

    useEffect(() => {
        adminPaymentApi.list(token).then(setPayments).finally(() => setLoading(false));
    }, []);

    const formatVND = (v: number) => new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(v);

    return (
        <div className="space-y-6">
            <div>
                <h1 className="text-2xl font-bold text-navy-900">Quản lý Thanh toán</h1>
                <p className="mt-1 text-sm text-gray-500">{payments.length} giao dịch</p>
            </div>

            {loading ? (
                <div className="space-y-3">{[...Array(5)].map((_, i) => <div key={i} className="h-16 skeleton rounded-lg" />)}</div>
            ) : (
                <div className="card-static overflow-x-auto">
                    <table className="w-full text-sm">
                        <thead className="border-b border-gray-100 bg-slate-50">
                            <tr>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">ID</th>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">Mã booking</th>
                                <th className="px-4 py-3 text-right font-medium text-gray-500">Số tiền</th>
                                <th className="px-4 py-3 text-center font-medium text-gray-500">Phương thức</th>
                                <th className="px-4 py-3 text-center font-medium text-gray-500">Trạng thái</th>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">Mã GD</th>
                                <th className="px-4 py-3 text-left font-medium text-gray-500">Thời gian</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-gray-50">
                            {payments.map((p) => (
                                <tr key={p.id} className="transition-colors hover:bg-slate-50/50">
                                    <td className="px-4 py-3 font-mono text-xs text-gray-400">#{p.id}</td>
                                    <td className="px-4 py-3 font-mono text-xs font-medium text-brand-500">{p.bookingCode}</td>
                                    <td className="px-4 py-3 text-right font-medium text-gray-900">{formatVND(p.amount)}</td>
                                    <td className="px-4 py-3 text-center">{METHOD_LABELS[p.method] ?? p.method}</td>
                                    <td className="px-4 py-3 text-center"><span className={`badge ${STATUS_BADGE[p.status]}`}>{STATUS_LABELS[p.status]}</span></td>
                                    <td className="px-4 py-3 font-mono text-xs text-gray-500 max-w-[120px] truncate">{p.transactionRef}</td>
                                    <td className="px-4 py-3 text-xs text-gray-500">{p.paidAt ? new Date(p.paidAt).toLocaleString("vi-VN") : "—"}</td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                    {payments.length === 0 && <div className="py-12 text-center text-gray-400">Chưa có giao dịch nào</div>}
                </div>
            )}
        </div>
    );
}
