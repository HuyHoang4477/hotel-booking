"use client";

import { useEffect, useState } from "react";
import { reportApi, hotelApi } from "@/lib/api/endpoints";
import type { OccupancyReportResponse, HotelResponse, ReportGroupBy } from "@/lib/api/types";
import { useToast } from "@/components/Toast";

function formatLocalDate(d: Date) {
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
}

export default function AdminReportsPage() {
    const { toast } = useToast();
    const [hotels, setHotels] = useState<HotelResponse[]>([]);
    const [selectedHotelId, setSelectedHotelId] = useState<number>(0);
    const [groupBy, setGroupBy] = useState<ReportGroupBy>("MONTH");
    const [from, setFrom] = useState(() => {
        const now = new Date();
        return formatLocalDate(new Date(now.getFullYear(), now.getMonth(), 1));
    });
    const [to, setTo] = useState(() => {
        const now = new Date();
        return formatLocalDate(new Date(now.getFullYear(), now.getMonth(), now.getDate() + 30));
    });
    const [report, setReport] = useState<OccupancyReportResponse | null>(null);
    const [loading, setLoading] = useState(false);

    const token = ""; // HttpOnly session is attached by the Next.js API proxy.

    useEffect(() => {
        hotelApi.list()
            .then((data) => {
                setHotels(data);
                if (data.length > 0) setSelectedHotelId(data[0].id);
            })
            .catch((err) => toast("error", err instanceof Error ? err.message : "Không thể tải danh sách khách sạn"));
    }, [toast]);

    const loadReport = async () => {
        if (!selectedHotelId) return;
        setLoading(true);
        try {
            const data = await reportApi.occupancy({ hotelId: selectedHotelId, groupBy, from, to }, token);
            setReport(data);
        } catch (err) {
            toast("error", err instanceof Error ? err.message : "Không thể tải báo cáo occupancy");
        } finally { setLoading(false); }
    };

    useEffect(() => { if (selectedHotelId) void loadReport(); }, [selectedHotelId, groupBy, from, to]); // eslint-disable-line react-hooks/exhaustive-deps

    const maxRate = report ? Math.max(...report.periods.map(p => p.occupancyRatePercent), 1) : 100;

    return (
        <div className="space-y-6">
            <div>
                <h1 className="text-2xl font-bold text-navy-900">Báo cáo Occupancy</h1>
                <p className="mt-1 text-sm text-gray-500">Tỷ lệ lấp đầy phòng theo thời gian</p>
            </div>

            {/* Filters */}
            <div className="card-static p-4">
                <div className="flex flex-wrap gap-3">
                    <select className="input !w-auto" value={selectedHotelId} onChange={(e) => setSelectedHotelId(Number(e.target.value))}>
                        {hotels.map(h => <option key={h.id} value={h.id}>{h.name}</option>)}
                    </select>
                    <select className="input !w-auto" value={groupBy} onChange={(e) => setGroupBy(e.target.value as ReportGroupBy)}>
                        <option value="MONTH">Theo tháng</option>
                        <option value="QUARTER">Theo quý</option>
                        <option value="YEAR">Theo năm</option>
                    </select>
                    <input type="date" className="input !w-auto" value={from} onChange={(e) => setFrom(e.target.value)} />
                    <input type="date" className="input !w-auto" value={to} onChange={(e) => setTo(e.target.value)} />
                </div>
            </div>

            {/* Chart */}
            {loading ? (
                <div className="h-64 skeleton rounded-lg" />
            ) : report && report.periods.length > 0 ? (
                <div className="card-static p-6">
                    <h2 className="mb-6 text-lg font-semibold text-navy-900">
                        {report.hotelName} — Occupancy Rate
                    </h2>
                    <div className="space-y-3">
                        {report.periods.map((period) => (
                            <div key={period.periodLabel} className="flex items-center gap-4">
                                <span className="w-24 text-right text-xs font-medium text-gray-500 shrink-0">
                                    {period.periodLabel}
                                </span>
                                <div className="flex-1 h-8 rounded-full bg-slate-100 overflow-hidden relative">
                                    <div
                                        className="h-full rounded-full transition-all duration-500"
                                        style={{
                                            width: `${Math.max(period.occupancyRatePercent, 2)}%`,
                                            background: period.occupancyRatePercent > 80
                                                ? "linear-gradient(90deg, #10b981, #059669)"
                                                : period.occupancyRatePercent > 50
                                                ? "linear-gradient(90deg, #f59e0b, #d97706)"
                                                : "linear-gradient(90deg, #ef4444, #dc2626)",
                                        }}
                                    />
                                    <span className="absolute inset-0 flex items-center justify-center text-xs font-bold text-gray-700">
                                        {period.occupancyRatePercent.toFixed(1)}%
                                    </span>
                                </div>
                                <span className="w-32 text-xs text-gray-500 shrink-0">
                                    {period.bookedRoomNights}/{period.totalRoomNights} đêm
                                </span>
                            </div>
                        ))}
                    </div>
                </div>
            ) : (
                <div className="card-static p-12 text-center text-gray-400">
                    {selectedHotelId ? "Không có dữ liệu cho khoảng thời gian này" : "Chọn khách sạn để xem báo cáo"}
                </div>
            )}
        </div>
    );
}
