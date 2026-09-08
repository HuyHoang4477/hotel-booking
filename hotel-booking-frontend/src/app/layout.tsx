import type { Metadata } from "next";
import "./globals.css";
import { AuthProvider } from "@/lib/auth/AuthContext";
import { Navbar } from "@/components/Navbar";
import { Footer } from "@/components/Footer";
import { ToastProvider } from "@/components/Toast";

export const metadata: Metadata = {
    title: "LuxStay - Đặt phòng khách sạn cao cấp",
    description: "Hệ thống đặt phòng khách sạn trực tuyến hàng đầu Việt Nam. Tìm và đặt phòng khách sạn cao cấp với giá tốt nhất.",
    keywords: "hotel booking, đặt phòng khách sạn, khách sạn, du lịch",
};

export default function RootLayout({
    children,
}: Readonly<{
    children: React.ReactNode;
}>) {
    return (
        <html lang="vi">
        <body className="flex min-h-screen flex-col antialiased">
        <AuthProvider>
            <ToastProvider>
                <Navbar />
                <main className="flex-1">{children}</main>
                <Footer />
            </ToastProvider>
        </AuthProvider>
        </body>
        </html>
    );
}