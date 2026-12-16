/**
 * API client dung chung cho toan bo frontend. Moi ham goi backend deu di
 * qua day de: (1) tu dong gan Authorization header khi co accessToken,
 * (2) parse loi theo dung dinh dang ErrorResponse cua backend
 *     (GlobalExceptionHandler - xem file Java tuong ung), (3) co 1 diem
 *     duy nhat de doi hanh vi fetch sau nay (vi du them retry, refresh
 *     token tu dong o buoc Auth).
 */

export const API_BASE_URL =
    typeof window === "undefined"
        ? (process.env.INTERNAL_API_URL ?? process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080")
        : (process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080");

export interface FieldError {
    field: string;
    message: string;
}

/**
 * Loi nem ra khi backend tra ve response khong thanh cong (status ngoai
 * 2xx). Giu nguyen status + message + fieldErrors de UI hien thi dung
 * (vi du hien thi loi tung o input theo fieldErrors).
 */
export class ApiError extends Error {
    readonly status: number;
    readonly fieldErrors?: FieldError[];

    constructor(status: number, message: string, fieldErrors?: FieldError[]) {
        super(message);
        this.name = "ApiError";
        this.status = status;
        this.fieldErrors = fieldErrors;
    }
}

export interface ApiFetchOptions extends Omit<RequestInit, "body"> {
    /** JWT access token, neu endpoint yeu cau dang nhap */
    accessToken?: string;
    /** Body se tu dong JSON.stringify - khong can tu lam o noi goi */
    body?: unknown;
    /** Query params se tu dong noi vao URL dang ?key=value */
    query?: Record<string, string | number | boolean | undefined | null>;
}

function buildQueryString(query?: ApiFetchOptions["query"]): string {
    if (!query) return "";
    const params = new URLSearchParams();
    for (const [key, value] of Object.entries(query)) {
        if (value !== undefined && value !== null && value !== "") {
            params.append(key, String(value));
        }
    }
    const qs = params.toString();
    return qs ? `?${qs}` : "";
}

/**
 * Goi API backend. Dung generic <T> de nguoi goi khai bao truoc kieu du
 * lieu tra ve (xem types.ts), giup toan bo luong du lieu duoc type-safe
 * tu API den component.
 */
export async function apiFetch<T>(path: string, options: ApiFetchOptions = {}): Promise<T> {
    const { accessToken, body, query, headers, ...rest } = options;

    const url = typeof window === "undefined"
        ? `${API_BASE_URL}${path}${buildQueryString(query)}`
        : `/api/backend${path.replace(/^\/api/, "")}${buildQueryString(query)}`;
    const response = await fetch(url, {
        ...rest,
        headers: {
            "Content-Type": "application/json",
            ...(accessToken ? { Authorization: `Bearer ${accessToken}` } : {}),
            ...headers,
        },
        body: body !== undefined ? JSON.stringify(body) : undefined,
        // Du lieu dat phong/gia phong thay doi lien tuc - khong de Next.js cache ngam
        cache: "no-store",
    });

    if (response.status === 204) {
        return undefined as T;
    }

    const isJson = response.headers.get("content-type")?.includes("application/json");
    const payload = isJson ? await response.json().catch(() => null) : null;

    if (!response.ok) {
        // Khop voi ErrorResponse ben backend: { message, fieldErrors, status, error, path, timestamp }
        const message = payload?.message ?? response.statusText ?? "Da xay ra loi khong xac dinh";
        throw new ApiError(response.status, message, payload?.fieldErrors);
    }

    return payload as T;
}
