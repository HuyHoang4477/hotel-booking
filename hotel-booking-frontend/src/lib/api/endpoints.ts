import { apiFetch } from "./client";
import type {
    AuthResponse,
    AvailabilitySearchResponse,
    BookingResponse,
    CreateHotelRequest,
    CreatePaymentResponse,
    CreateRoomRequest,
    CreateRoomTypeRequest,
    DashboardTimelineResponse,
    HoldBookingRequest,
    HotelResponse,
    LoginRequest,
    MessageResponse,
    OccupancyReportResponse,
    OtpVerifyRequest,
    PaymentResponse,
    RegisterRequest,
    ReportGroupBy,
    RoomResponse,
    RoomTypeResponse,
} from "./types";

/**
 * Moi nhom endpoint tuong ung 1 Controller ben backend, dat ten giong het
 * de de doi chieu khi debug. Cac ham can dang nhap deu nhan `accessToken`
 * lam tham so cuoi - viec lay token tu dau (cookie/context) se lam o buoc
 * "Auth" tiep theo, doc lap voi lop nay.
 */

export const authApi = {
    register: (data: RegisterRequest) =>
        apiFetch<MessageResponse>("/api/auth/register", { method: "POST", body: data }),

    resendOtp: (email: string) =>
        apiFetch<MessageResponse>("/api/auth/otp/send", { method: "POST", body: { email } }),

    verifyOtp: (data: OtpVerifyRequest) =>
        apiFetch<MessageResponse>("/api/auth/otp/verify", { method: "POST", body: data }),

    login: (data: LoginRequest) =>
        apiFetch<AuthResponse>("/api/auth/login", { method: "POST", body: data }),

    refresh: (refreshToken: string) =>
        apiFetch<AuthResponse>("/api/auth/refresh", { method: "POST", body: { refreshToken } }),
};

export const hotelApi = {
    list: () => apiFetch<HotelResponse[]>("/api/hotels"),

    get: (id: number) => apiFetch<HotelResponse>(`/api/hotels/${id}`),

    create: (data: CreateHotelRequest, accessToken: string) =>
        apiFetch<HotelResponse>("/api/hotels", { method: "POST", body: data, accessToken }),
};

export const roomTypeApi = {
    list: (hotelId?: number) =>
        apiFetch<RoomTypeResponse[]>("/api/room-types", { query: { hotelId } }),

    get: (id: number) => apiFetch<RoomTypeResponse>(`/api/room-types/${id}`),

    create: (data: CreateRoomTypeRequest, accessToken: string) =>
        apiFetch<RoomTypeResponse>("/api/room-types", { method: "POST", body: data, accessToken }),
};

export const roomApi = {
    listByRoomType: (roomTypeId: number, accessToken: string) =>
        apiFetch<RoomResponse[]>("/api/rooms", { query: { roomTypeId }, accessToken }),

    create: (data: CreateRoomRequest, accessToken: string) =>
        apiFetch<RoomResponse>("/api/rooms", { method: "POST", body: data, accessToken }),
};

export const availabilityApi = {
    search: (params: {
        hotelId?: number;
        checkIn: string;
        checkOut: string;
        guests?: number;
        rooms?: number;
    }) => apiFetch<AvailabilitySearchResponse[]>("/api/availability/search", { query: params }),
};

export const bookingApi = {
    hold: (data: HoldBookingRequest, accessToken: string) =>
        apiFetch<BookingResponse>("/api/bookings/hold", { method: "POST", body: data, accessToken }),

    confirm: (bookingId: number, accessToken: string) =>
        apiFetch<BookingResponse>(`/api/bookings/${bookingId}/confirm`, { method: "POST", accessToken }),

    cancel: (bookingId: number, accessToken: string) =>
        apiFetch<BookingResponse>(`/api/bookings/${bookingId}/cancel`, { method: "POST", accessToken }),

    myBookings: (accessToken: string) =>
        apiFetch<BookingResponse[]>("/api/bookings/me", { accessToken }),

    get: (bookingId: number, accessToken: string) =>
        apiFetch<BookingResponse>(`/api/bookings/${bookingId}`, { accessToken }),
};

export const paymentApi = {
    create: (bookingId: number, accessToken: string) =>
        apiFetch<CreatePaymentResponse>(`/api/payments/bookings/${bookingId}/create`, {
            method: "POST",
            accessToken,
        }),

    get: (paymentId: number, accessToken: string) =>
        apiFetch<PaymentResponse>(`/api/payments/${paymentId}`, { accessToken }),
};

export const adminDashboardApi = {
    timeline: (params: { hotelId: number; from: string; to: string }, accessToken: string) =>
        apiFetch<DashboardTimelineResponse>("/api/admin/dashboard/timeline", {
            query: params,
            accessToken,
        }),
};

export const reportApi = {
    occupancy: (
        params: { hotelId: number; groupBy?: ReportGroupBy; from: string; to: string },
        accessToken: string
    ) =>
        apiFetch<OccupancyReportResponse>("/api/reports/occupancy", { query: params, accessToken }),
};