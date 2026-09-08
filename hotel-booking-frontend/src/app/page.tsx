import { SearchForm } from "@/components/SearchForm";
import Link from "next/link";

export default function HomePage() {
    return (
        <>
            {/* ─── Hero ─────────────────────────────────────────── */}
            <section className="relative overflow-hidden bg-navy-900">
                {/* Background pattern */}
                <div className="absolute inset-0 opacity-10">
                    <div className="absolute inset-0" style={{
                        backgroundImage: `url("data:image/svg+xml,%3Csvg width='60' height='60' viewBox='0 0 60 60' xmlns='http://www.w3.org/2000/svg'%3E%3Cg fill='none' fill-rule='evenodd'%3E%3Cg fill='%23d4a853' fill-opacity='0.4'%3E%3Cpath d='M36 34v-4h-2v4h-4v2h4v4h2v-4h4v-2h-4zm0-30V0h-2v4h-4v2h4v4h2V6h4V4h-4zM6 34v-4H4v4H0v2h4v4h2v-4h4v-2H6zM6 4V0H4v4H0v2h4v4h2V6h4V4H6z'/%3E%3C/g%3E%3C/g%3E%3C/svg%3E")`,
                    }} />
                </div>

                {/* Gradient overlay */}
                <div className="absolute inset-0 bg-gradient-to-b from-navy-900/50 via-navy-900/80 to-navy-900" />

                <div className="relative page-container py-24 md:py-32 lg:py-40">
                    <div className="mx-auto max-w-3xl text-center">
                        <h1 className="animate-fade-in-up font-heading text-4xl font-bold text-white md:text-5xl lg:text-6xl">
                            Trải nghiệm{" "}
                            <span className="bg-gradient-to-r from-brand-300 to-brand-500 bg-clip-text text-transparent">
                                nghỉ dưỡng
                            </span>{" "}
                            đẳng cấp
                        </h1>
                        <p className="mt-5 animate-fade-in-up text-lg text-navy-200 md:text-xl" style={{ animationDelay: "0.1s" }}>
                            Tìm và đặt phòng khách sạn cao cấp trên khắp Việt Nam. Đảm bảo giá tốt nhất, thanh toán an toàn.
                        </p>
                    </div>

                    {/* Search Form */}
                    <div className="mx-auto mt-10 max-w-4xl animate-fade-in-up" style={{ animationDelay: "0.2s" }}>
                        <SearchForm />
                    </div>
                </div>
            </section>

            {/* ─── Featured Destinations & Resorts ──────────────── */}
            <section className="py-20 bg-gray-50/50">
                <div className="page-container">
                    <div className="flex flex-col justify-between gap-4 md:flex-row md:items-end">
                        <div>
                            <h2 className="section-heading">Điểm đến & Resort nổi bật</h2>
                            <p className="section-subheading">Khám phá các kỳ nghỉ thiên đường được yêu thích nhất</p>
                        </div>
                        <Link href="/hotels" className="btn border border-navy-200 bg-white text-navy-800 hover:bg-gray-50 flex items-center gap-1.5 self-start md:self-auto">
                            Xem tất cả khách sạn
                            <svg className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 5l7 7-7 7" />
                            </svg>
                        </Link>
                    </div>

                    <div className="mt-10 grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-4">
                        {[
                            {
                                id: 1,
                                name: "Vinpearl Resort & Spa",
                                location: "Đà Nẵng",
                                price: "2.450.000 ₫",
                                image: "https://images.unsplash.com/photo-1566073771259-6a8506099945?auto=format&fit=crop&w=800&q=80",
                                rating: "4.9",
                                photos: "5 ảnh"
                            },
                            {
                                id: 2,
                                name: "JW Marriott Emerald Bay",
                                location: "Phú Quốc",
                                price: "5.800.000 ₫",
                                image: "https://images.unsplash.com/photo-1542314831-068cd1dbfeeb?auto=format&fit=crop&w=800&q=80",
                                rating: "5.0",
                                photos: "5 ảnh"
                            },
                            {
                                id: 3,
                                name: "Capella Hanoi",
                                location: "Hà Nội",
                                price: "6.500.000 ₫",
                                image: "https://images.unsplash.com/photo-1564501049412-61c2a3083791?auto=format&fit=crop&w=800&q=80",
                                rating: "4.9",
                                photos: "5 ảnh"
                            },
                            {
                                id: 5,
                                name: "Hotel de la Coupole",
                                location: "Sa Pa",
                                price: "3.100.000 ₫",
                                image: "https://images.unsplash.com/photo-1576013551627-0cc20b96c2a7?auto=format&fit=crop&w=800&q=80",
                                rating: "4.8",
                                photos: "4 ảnh"
                            }
                        ].map((resort) => (
                            <Link key={resort.id} href={`/hotels/${resort.id}`} className="card overflow-hidden group flex flex-col transition-all duration-300 hover:shadow-xl hover:-translate-y-1">
                                <div className="relative h-52 w-full overflow-hidden bg-navy-900">
                                    <img
                                        src={resort.image}
                                        alt={resort.name}
                                        className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-110"
                                        loading="lazy"
                                    />
                                    <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-black/20 to-transparent" />
                                    
                                    <div className="absolute top-3 left-3 rounded-full bg-brand-500/90 px-2.5 py-0.5 text-xs font-semibold text-white backdrop-blur-sm">
                                        ★ {resort.rating}
                                    </div>

                                    <div className="absolute top-3 right-3 rounded-full bg-black/60 px-2.5 py-0.5 text-xs text-white backdrop-blur-sm">
                                        📸 {resort.photos}
                                    </div>

                                    <div className="absolute bottom-3 left-3 right-3">
                                        <p className="text-xs font-medium text-brand-300">{resort.location}</p>
                                        <h3 className="font-heading text-lg font-bold text-white group-hover:text-brand-300 transition-colors drop-shadow-sm line-clamp-1">
                                            {resort.name}
                                        </h3>
                                    </div>
                                </div>
                                <div className="p-4 flex items-center justify-between">
                                    <div>
                                        <span className="text-[11px] text-gray-400">Giá chỉ từ</span>
                                        <p className="font-bold text-brand-600 text-sm">{resort.price}<span className="text-[10px] text-gray-400 font-normal">/đêm</span></p>
                                    </div>
                                    <span className="text-xs font-semibold text-navy-800 group-hover:text-brand-600 transition-colors">
                                        Khám phá →
                                    </span>
                                </div>
                            </Link>
                        ))}
                    </div>
                </div>
            </section>

            {/* ─── Features ─────────────────────────────────────── */}
            <section className="py-20">
                <div className="page-container">
                    <div className="text-center">
                        <h2 className="section-heading">Tại sao chọn LuxStay?</h2>
                        <p className="section-subheading">Nền tảng đặt phòng đáng tin cậy</p>
                    </div>

                    <div className="mt-12 grid grid-cols-1 gap-8 sm:grid-cols-2 lg:grid-cols-3">
                        {[
                            {
                                icon: (
                                    <svg className="h-7 w-7" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
                                    </svg>
                                ),
                                title: "Thanh toán an toàn",
                                desc: "Tích hợp VNPay, đảm bảo giao dịch được bảo mật tuyệt đối.",
                            },
                            {
                                icon: (
                                    <svg className="h-7 w-7" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z" />
                                    </svg>
                                ),
                                title: "Đặt phòng tức thì",
                                desc: "Xác nhận đặt phòng nhanh chóng, giữ chỗ 10 phút để thanh toán.",
                            },
                            {
                                icon: (
                                    <svg className="h-7 w-7" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M3 12l2-2m0 0l7-7 7 7M5 10v10a1 1 0 001 1h3m10-11l2 2m-2-2v10a1 1 0 01-1 1h-3m-6 0a1 1 0 001-1v-4a1 1 0 011-1h2a1 1 0 011 1v4a1 1 0 001 1m-6 0h6" />
                                    </svg>
                                ),
                                title: "Đa dạng lựa chọn",
                                desc: "Hàng trăm loại phòng từ standard đến suite cao cấp.",
                            },
                        ].map((feature, i) => (
                            <div key={i} className="card p-8 text-center">
                                <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-brand-50 text-brand-500">
                                    {feature.icon}
                                </div>
                                <h3 className="mt-5 text-lg font-bold text-navy-900">{feature.title}</h3>
                                <p className="mt-2 text-sm text-gray-500 leading-relaxed">{feature.desc}</p>
                            </div>
                        ))}
                    </div>
                </div>
            </section>

            {/* ─── CTA ──────────────────────────────────────────── */}
            <section className="bg-gradient-to-r from-navy-800 to-navy-900 py-16">
                <div className="page-container text-center">
                    <h2 className="font-heading text-3xl font-bold text-white md:text-4xl">
                        Sẵn sàng cho chuyến đi tiếp theo?
                    </h2>
                    <p className="mt-3 text-navy-200">
                        Tìm phòng khách sạn phù hợp ngay hôm nay
                    </p>
                    <div className="mt-8 flex flex-wrap items-center justify-center gap-4">
                        <Link href="/search" className="btn-primary btn-lg">
                            Tìm phòng ngay
                        </Link>
                        <Link href="/hotels" className="btn border border-white/20 bg-white/5 text-white hover:bg-white/10 btn-lg">
                            Xem khách sạn
                        </Link>
                    </div>
                </div>
            </section>
        </>
    );
}