"use client";

import { usePathname } from "next/navigation";
import { Navbar } from "@/components/Navbar";
import { Footer } from "@/components/Footer";

/**
 * Wrapper ẩn Navbar/Footer cho các route admin/staff vì chúng có layout riêng
 * với sidebar navigation. Chi render Navbar/Footer cho guest-facing pages.
 */
export function ConditionalLayout({ children }: { children: React.ReactNode }) {
    const pathname = usePathname();
    const isAdminOrStaff = pathname.startsWith("/admin") || pathname.startsWith("/staff");

    if (isAdminOrStaff) {
        return <>{children}</>;
    }

    return (
        <>
            <Navbar />
            <main className="flex-1">{children}</main>
            <Footer />
        </>
    );
}
