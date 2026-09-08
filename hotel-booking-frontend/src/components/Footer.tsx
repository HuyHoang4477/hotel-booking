import Link from "next/link";

export function Footer() {
    return (
        <footer className="mt-auto border-t border-gray-100 bg-navy-900">
            <div className="page-container py-12">
                <div className="grid grid-cols-1 gap-8 md:grid-cols-4">
                    {/* Brand */}
                    <div className="md:col-span-1">
                        <div className="flex items-center gap-2.5">
                            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-brand-400 to-brand-600">
                                <svg className="h-5 w-5 text-white" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 21V5a2 2 0 00-2-2H7a2 2 0 00-2 2v16m14 0h2m-2 0h-5m-9 0H3m2 0h5M9 7h1m-1 4h1m4-4h1m-1 4h1m-5 10v-5a1 1 0 011-1h2a1 1 0 011 1v5m-4 0h4" />
                                </svg>
                            </div>
                            <span className="font-heading text-xl font-bold text-white">LuxStay</span>
                        </div>
                        <p className="mt-3 text-sm text-navy-300">
                            Hệ thống đặt phòng khách sạn trực tuyến hàng đầu Việt Nam.
                        </p>
                    </div>

                    {/* Links */}
                    <div>
                        <h3 className="text-sm font-semibold uppercase tracking-wider text-brand-400">Khám phá</h3>
                        <ul className="mt-4 space-y-2">
                            <li><Link href="/search" className="text-sm text-navy-300 hover:text-white transition-colors">Tìm phòng</Link></li>
                            <li><Link href="/hotels" className="text-sm text-navy-300 hover:text-white transition-colors">Khách sạn</Link></li>
                        </ul>
                    </div>
                    <div>
                        <h3 className="text-sm font-semibold uppercase tracking-wider text-brand-400">Tài khoản</h3>
                        <ul className="mt-4 space-y-2">
                            <li><Link href="/login" className="text-sm text-navy-300 hover:text-white transition-colors">Đăng nhập</Link></li>
                            <li><Link href="/register" className="text-sm text-navy-300 hover:text-white transition-colors">Đăng ký</Link></li>
                            <li><Link href="/account/bookings" className="text-sm text-navy-300 hover:text-white transition-colors">Đơn đặt phòng</Link></li>
                        </ul>
                    </div>
                    <div>
                        <h3 className="text-sm font-semibold uppercase tracking-wider text-brand-400">Liên hệ</h3>
                        <ul className="mt-4 space-y-2">
                            <li className="text-sm text-navy-300">📧 support@luxstay.vn</li>
                            <li className="text-sm text-navy-300">📞 1900 xxxx</li>
                            <li className="text-sm text-navy-300">📍 TP. Hồ Chí Minh, Việt Nam</li>
                        </ul>
                    </div>
                </div>

                <div className="mt-10 border-t border-navy-700 pt-6 text-center">
                    <p className="text-xs text-navy-400">
                        © {new Date().getFullYear()} LuxStay. Tất cả quyền được bảo lưu.
                    </p>
                </div>
            </div>
        </footer>
    );
}
