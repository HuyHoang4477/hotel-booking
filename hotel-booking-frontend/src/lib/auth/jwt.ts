/**
 * Decode phan payload cua JWT (KHONG xac thuc chu ky). Chi dung de doc
 * thong tin hien thi (role, email, exp) o phia Next.js server/middleware
 * - KHONG dung ket qua nay lam can cu cap quyen truy cap du lieu that.
 *
 * An toan thuc su van nam o backend: moi request goi API deu gui kem JWT
 * goc (accessToken) trong header Authorization, va Spring Security tu xac
 * thuc chu ky + @PreAuthorize tren tung endpoint (xem SecurityConfig va
 * JwtTokenProvider ben backend). Middleware o day CHI phuc vu UX (redirect
 * som truoc khi render trang, tranh nguoi dung thay "nhap nhoang" trang bi
 * chan), khong phai lop bao mat.
 *
 * Dung atob() thay vi thu vien jsonwebtoken vi Edge Runtime (noi
 * middleware.ts chay) khong ho tro day du Node.js crypto API.
 */

export interface JwtPayload {
    sub: string; // email
    uid: number;
    role: "ROLE_GUEST" | "ROLE_STAFF" | "ROLE_ADMIN";
    hid?: number; // assignedHotelId - chi co voi STAFF
    type: "ACCESS" | "REFRESH";
    iat: number;
    exp: number;
}

export function decodeJwtPayload(token: string): JwtPayload | null {
    try {
        const segment = token.split(".")[1];
        if (!segment) return null;

        const base64 = segment.replace(/-/g, "+").replace(/_/g, "/");
        const padded = base64.padEnd(base64.length + ((4 - (base64.length % 4)) % 4), "=");
        const json = atob(padded);

        return JSON.parse(json) as JwtPayload;
    } catch {
        return null;
    }
}

export function isExpired(payload: Pick<JwtPayload, "exp">): boolean {
    const nowSeconds = Math.floor(Date.now() / 1000);
    return payload.exp < nowSeconds;
}