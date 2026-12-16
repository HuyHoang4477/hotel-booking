import { apiFetch } from "./client";
import type {
    AuthResponse,
    AvailabilitySearchResponse,
    BookingResponse,
    ChangePasswordRequest,
    CreateHotelRequest,
    CreatePaymentResponse,
    CreateRoomRequest,
    CreateRoomTypeRequest,
    CreateStaffRequest,
    DashboardSummaryResponse,
    DashboardTimelineResponse,
    ForgotPasswordRequest,
    HoldBookingRequest,
    HotelResponse,
    LoginRequest,
    MessageResponse,
    OccupancyReportResponse,
    OtpVerifyRequest,
    PaymentResponse,
    ProfileResponse,
    RegisterRequest,
    ReportGroupBy,
    ResetPasswordRequest,
    RoomResponse,
    RoomTypeResponse,
    UpdateHotelRequest,
    UpdateProfileRequest,
    UpdateRoomRequest,
    UpdateRoomStatusRequest,
    UpdateRoomTypeRequest,
    UserResponse,
    WalkInBookingRequest,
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

    forgotPassword: (data: ForgotPasswordRequest) =>
        apiFetch<MessageResponse>("/api/auth/forgot-password", { method: "POST", body: data }),

    resetPassword: (data: ResetPasswordRequest) =>
        apiFetch<MessageResponse>("/api/auth/reset-password", { method: "POST", body: data }),

    getProfile: (accessToken?: string) =>
        apiFetch<ProfileResponse>("/api/auth/profile", { accessToken }),

    updateProfile: (data: UpdateProfileRequest, accessToken?: string) =>
        apiFetch<ProfileResponse>("/api/auth/profile", { method: "PUT", body: data, accessToken }),

    changePassword: (data: ChangePasswordRequest, accessToken?: string) =>
        apiFetch<MessageResponse>("/api/auth/change-password", { method: "POST", body: data, accessToken }),
};

export const hotelApi = {
    list: () => apiFetch<HotelResponse[]>("/api/hotels"),

    get: (id: number) => apiFetch<HotelResponse>(`/api/hotels/${id}`),

    create: (data: CreateHotelRequest, accessToken: string) =>
        apiFetch<HotelResponse>("/api/hotels", { method: "POST", body: data, accessToken }),

    update: (id: number, data: UpdateHotelRequest, accessToken: string) =>
        apiFetch<HotelResponse>(`/api/hotels/${id}`, { method: "PUT", body: data, accessToken }),

    delete: (id: number, accessToken: string) =>
        apiFetch<void>(`/api/hotels/${id}`, { method: "DELETE", accessToken }),

    toggleActive: (id: number, accessToken: string) =>
        apiFetch<HotelResponse>(`/api/hotels/${id}/toggle-active`, { method: "PATCH", accessToken }),
};

export const roomTypeApi = {
    list: (hotelId?: number) =>
        apiFetch<RoomTypeResponse[]>("/api/room-types", { query: { hotelId } }),

    get: (id: number) => apiFetch<RoomTypeResponse>(`/api/room-types/${id}`),

    create: (data: CreateRoomTypeRequest, accessToken: string) =>
        apiFetch<RoomTypeResponse>("/api/room-types", { method: "POST", body: data, accessToken }),

    update: (id: number, data: UpdateRoomTypeRequest, accessToken: string) =>
        apiFetch<RoomTypeResponse>(`/api/room-types/${id}`, { method: "PUT", body: data, accessToken }),

    delete: (id: number, accessToken: string) =>
        apiFetch<void>(`/api/room-types/${id}`, { method: "DELETE", accessToken }),

    toggleActive: (id: number, accessToken: string) =>
        apiFetch<RoomTypeResponse>(`/api/room-types/${id}/toggle-active`, { method: "PATCH", accessToken }),
};

export const roomApi = {
    listByRoomType: (roomTypeId: number, accessToken: string) =>
        apiFetch<RoomResponse[]>("/api/rooms", { query: { roomTypeId }, accessToken }),

    create: (data: CreateRoomRequest, accessToken: string) =>
        apiFetch<RoomResponse>("/api/rooms", { method: "POST", body: data, accessToken }),

    update: (id: number, data: UpdateRoomRequest, accessToken: string) =>
        apiFetch<RoomResponse>(`/api/rooms/${id}`, { method: "PUT", body: data, accessToken }),

    updateStatus: (id: number, data: UpdateRoomStatusRequest, accessToken: string) =>
        apiFetch<RoomResponse>(`/api/rooms/${id}/status`, { method: "PATCH", body: data, accessToken }),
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

    checkIn: (bookingId: number, accessToken: string) =>
        apiFetch<BookingResponse>(`/api/bookings/${bookingId}/check-in`, { method: "POST", accessToken }),

    checkOut: (bookingId: number, accessToken: string) =>
        apiFetch<BookingResponse>(`/api/bookings/${bookingId}/check-out`, { method: "POST", accessToken }),

    walkIn: (data: WalkInBookingRequest, accessToken: string) =>
        apiFetch<BookingResponse>("/api/bookings/walk-in", { method: "POST", body: data, accessToken }),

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

    summary: (accessToken: string) =>
        apiFetch<DashboardSummaryResponse>("/api/admin/dashboard/summary", { accessToken }),
};

export const adminBookingApi = {
    list: (params: { hotelId?: number; status?: string }, accessToken: string) =>
        apiFetch<BookingResponse[]>("/api/admin/bookings", { query: params, accessToken }),
};

export const adminPaymentApi = {
    list: (accessToken: string) =>
        apiFetch<PaymentResponse[]>("/api/admin/payments", { accessToken }),
};

export const adminUserApi = {
    list: (role?: string, accessToken?: string) =>
        apiFetch<UserResponse[]>("/api/admin/users", { query: { role }, accessToken }),

    get: (id: number, accessToken: string) =>
        apiFetch<UserResponse>(`/api/admin/users/${id}`, { accessToken }),

    createStaff: (data: CreateStaffRequest, accessToken: string) =>
        apiFetch<UserResponse>("/api/admin/users/staff", { method: "POST", body: data, accessToken }),

    toggleLock: (id: number, accessToken: string) =>
        apiFetch<UserResponse>(`/api/admin/users/${id}/toggle-lock`, { method: "PATCH", accessToken }),

    assignHotel: (id: number, hotelId: number | null, accessToken: string) =>
        apiFetch<UserResponse>(`/api/admin/users/${id}/assign-hotel`, {
            method: "PATCH",
            body: { hotelId },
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