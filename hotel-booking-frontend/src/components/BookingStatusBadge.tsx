import type { BookingStatus } from "@/lib/api/types";

const STATUS_CONFIG: Record<BookingStatus, { label: string; className: string }> = {
    PENDING_PAYMENT: { label: "Chờ thanh toán", className: "badge-warning" },
    CONFIRMED: { label: "Đã xác nhận", className: "badge-success" },
    CHECKED_IN: { label: "Đã nhận phòng", className: "badge-info" },
    CHECKED_OUT: { label: "Đã trả phòng", className: "badge-neutral" },
    CANCELLED: { label: "Đã huỷ", className: "badge-danger" },
    EXPIRED: { label: "Hết hạn", className: "badge-neutral" },
};

export function BookingStatusBadge({ status }: { status: BookingStatus }) {
    const config = STATUS_CONFIG[status] ?? { label: status, className: "badge-neutral" };
    return <span className={config.className}>{config.label}</span>;
}
