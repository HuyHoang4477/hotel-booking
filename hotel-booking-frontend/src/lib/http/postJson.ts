import { apiFetch, type ApiFetchOptions } from "@/lib/api/client";
import { getAccessToken } from "@/lib/auth/session";

/**
 * Goi backend TRUC TIEP tu server cua Next.js (Server Component / Server
 * Action), tu doc access token tu httpOnly cookie thay vi phai truyen tay.
 * Se duoc dung nhieu tu buoc 4 (Booking) tro di, khi cac trang can du lieu
 * rieng cua nguoi dung dang nhap.
 *
 * Uu diem so voi goi thang tu Client Component: token khong bao gio lo
 * ra ngoai trinh duyet (khong the bi doc boi script XSS), va khong bi
 * vuong CORS vi day la goi server-to-server.
 */
export async function authFetch<T>(
    path: string,
    options: Omit<ApiFetchOptions, "accessToken"> = {}
): Promise<T> {
    const accessToken = getAccessToken();
    if (!accessToken) {
        throw new Error("UNAUTHENTICATED");
    }
    return apiFetch<T>(path, { ...options, accessToken });
}