# Hotel Booking Frontend

Next.js 14 (App Router) + TypeScript + Tailwind - frontend cho
`hotel-booking-system` (Spring Boot).

## Cai dat & chay

```bash
npm install
cp .env.local.example .env.local   # sua NEXT_PUBLIC_API_URL neu backend chay port/domain khac
npm run dev
```

Mo `http://localhost:3000`. Trang chu se tu kiem tra ket noi toi backend
(`GET /actuator/health`) va hien thi trang thai - neu bao loi "Khong ket
noi duoc backend", kiem tra lai backend co dang chay va bien
`app.cors.allowed-origins` o backend co bao gom `http://localhost:3000`
hay khong.

## Cau truc thu muc

```
src/
  app/
    layout.tsx       -> layout goc, import globals.css
    page.tsx          -> trang chu (kiem tra ket noi API)
    globals.css       -> Tailwind directives
  lib/
    api/
      client.ts       -> apiFetch() dung chung: gan Bearer token, parse loi theo ErrorResponse
      types.ts        -> TypeScript type khop 1-1 voi DTO backend
      endpoints.ts    -> ham goi API co kieu du lieu, nhom theo Controller backend
```

## Quy uoc goi API

Moi lan can goi backend, dung ham tu `src/lib/api/endpoints.ts` thay vi
`fetch` truc tiep, vi du:

```ts
import { availabilityApi } from "@/lib/api/endpoints";

const results = await availabilityApi.search({
  checkIn: "2026-12-20",
  checkOut: "2026-12-22",
  guests: 2,
});
```

Loi tra ve se la instance cua `ApiError` (co `status`, `message`,
`fieldErrors`) - bat bang `try/catch` va doc `error.fieldErrors` de hien
thi loi tung o input khi can.

## Kien truc Auth (BFF pattern voi httpOnly cookie)

Thay vi luu JWT trong `localStorage` (de bi danh cap qua XSS), frontend dung
Next.js Route Handler (`src/app/api/auth/**`) lam BFF (Backend-For-Frontend):

1. Client Component (form dang ky/dang nhap) chi goi **route noi bo** cua
   Next.js (`/api/auth/login`...), khong goi thang backend Spring Boot ->
   tranh luon van de CORS cho cac request Auth.
2. Route Handler goi backend that (qua `src/lib/api/endpoints.ts`), nhan ve
   `accessToken`/`refreshToken`, luu vao 2 cookie **httpOnly** (`src/lib/auth/cookies.ts`)
   - JS phia trinh duyet khong doc duoc, chan hoan toan nguy co XSS lay cap token.
3. `middleware.ts` doc (khong xac thuc chu ky) claim `role` trong access
   token de quyet dinh cho qua/redirect ve `/login` - CHI la UX-level, khong
   phai lop bao mat that (xem comment chi tiet trong `jwt.ts`).
4. Server Component/Server Action dung `src/lib/auth/session.ts` va
   `src/lib/api/server-client.ts` de doc cookie va goi API can xac thuc **tu
   phia server**, token khong bao gio ra khoi Next.js server.
5. Cac trang can hien thi trang thai dang nhap (Navbar) dung
   `src/lib/auth/AuthContext.tsx` (Client Context) goi `/api/auth/me`.

```
src/
  middleware.ts               -> chan /admin, /staff, /account theo Role
  lib/
    auth/
      jwt.ts                  -> decode JWT thuan (Edge-safe, khong xac thuc chu ky)
      cookies.ts               -> ghi/xoa httpOnly cookie (chi dung trong Route Handler)
      session.ts               -> doc session hien tai (Server Component)
      AuthContext.tsx          -> state dang nhap phia client (cho Navbar)
    api/
      server-client.ts         -> goi backend co xac thuc tu Server Component
      route-helpers.ts         -> chuan hoa loi tra ve tu Route Handler
    http/
      postJson.ts              -> goi Route Handler noi bo tu Client Component
  app/
    api/auth/{register,otp/send,otp/verify,login,refresh,logout,me}/route.ts
    register/, verify-otp/, login/    -> trang Auth
    account/, staff/, admin/          -> trang duoc middleware bao ve (placeholder)
```

## Server Actions cho hanh dong can dang nhap (Hold/Cancel/Payment)

Tu buoc 4, cac hanh dong CAN dang nhap va duoc kich hoat boi click chuot
(giu phong, huy, tao giao dich thanh toan) dung **Server Action**
(`"use server"`, xem `src/app/book/actions.ts`) thay vi Route Handler rieng:

- Client Component goi thang ham Server Action nhu 1 async function binh
  thuong - Next.js tu lo phan network ngam.
- Ben trong Server Action, dung `authFetch()` (da xay o buoc 2) de tu doc
  token tu httpOnly cookie va goi thang backend - token khong bao gio
  xuong trinh duyet.
- Con GET du lieu (doc booking, room type...) trong Server Component thi
  goi truc tiep ham trong `src/lib/api/endpoints.ts` kem token lay tu
  `getAccessToken()` (`src/lib/auth/session.ts`), khong can Server Action
  (Server Component khong the co onClick nen khong can "action", chi can
  fetch du lieu de render).

Quy tac chon: **doc du lieu de hien thi trang** -> Server Component + ham
trong `endpoints.ts`. **Hanh dong nguoi dung kich hoat (submit/click) va
can dang nhap** -> Server Action trong `actions.ts` cua route tuong ung.

## Gioi han da biet (buoc 6)

- Chua co man hinh tao tai khoan STAFF (backend cung chua co endpoint
  `POST /api/users` de Admin tao STAFF kem `assignedHotel`). Muon test
  Staff Dashboard voi 1 tai khoan STAFF that, hien phai tao thu cong trong
  DB: `UPDATE app_user SET role_id = (SELECT id FROM role WHERE name = 'ROLE_STAFF'), assigned_hotel_id = <id> WHERE email = '...'`.
  Day la diem mo rong hop ly cho backend (them AdminUserController) o buoc sau.

## UX hoan thien (buoc 8)

- **Loading**: moi route co fetch du lieu server-side deu co `loading.tsx`
  rieng (Next.js tu bao trong Suspense theo route segment) - nguoi dung
  thay spinner ngay thay vi man hinh trang khi cho API.
- **Error handling**:
  - `error.tsx` (goc) bat moi loi runtime khong mong muon, co nut "Thu lai".
  - `not-found.tsx` cho route khong ton tai.
  - Loi API (403/404/400...) van duoc tung page tu try/catch va hien thi
    inline (khong dung error.tsx cho loi nghiep vu binh thuong).
  - Loi **UNAUTHENTICATED** (het phien giua chung, vi du access token het
    han sau 30 phut trong luc dang dien form) duoc `redirectOnAuthError()`
    tu dong redirect ve `/login?redirectTo=...` thay vi chi hien thong
    bao tinh - ap dung cho moi Server Action (Hold/Cancel/Payment,
    Create Hotel/RoomType/Room).
  - Cac Server Component doc du lieu can dang nhap deu dung `redirect()`
    (khong phai hien thi chu "vui long dang nhap lai") khi khong co token -
    dong nhat toan app.
- **Responsive**: `Navbar` co menu hamburger rieng cho mobile (`sm:hidden`
  / `hidden sm:flex`), cac form/bang deu dung Tailwind responsive classes
  (`grid-cols-1 sm:grid-cols-*`, `overflow-x-auto` cho bang Timeline/Report).

## Deploy

Xem `DEPLOY.md` - huong dan deploy frontend (Vercel) + backend (Docker
Compose tren VPS) va checklist bien moi truong production (CORS, VNPay
return URL, JWT secret, cookie secure...).

## Buoc tiep theo

1. ~~Khoi tao Next.js + ket noi API~~ (xong)
2. ~~Auth: dang ky, OTP, dang nhap, bao ve route theo Role~~ (xong)
3. ~~Trang tim kiem phong trong (Public)~~ (xong)
4. ~~Luong dat phong: Hold + dem nguoc + Thanh toan~~ (xong)
5. ~~Trang "Booking cua toi" (Guest)~~ (xong)
6. ~~Trang Admin/Staff: Quan ly Inventory + Dashboard Timeline~~ (xong)
7. ~~Trang Report (Occupancy Rate) voi bieu do~~ (xong)
8. ~~Hoan thien UX + Deploy~~ (xong)
