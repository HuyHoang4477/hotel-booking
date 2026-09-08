/** @type {import('tailwindcss').Config} */
const config = {
    content: [
        "./src/app/**/*.{js,ts,jsx,tsx,mdx}",
        "./src/components/**/*.{js,ts,jsx,tsx,mdx}",
    ],
    theme: {
        extend: {
            colors: {
                brand: {
                    50: "#f8f6f0",
                    100: "#efe9d8",
                    200: "#ddd2b0",
                    300: "#c9b680",
                    400: "#d4a853",
                    500: "#b8922e",
                    600: "#9a7a25",
                    700: "#7c621e",
                    800: "#5e4a17",
                    900: "#3f3210",
                },
                navy: {
                    50: "#f0f3f9",
                    100: "#d9e0ef",
                    200: "#b3c1df",
                    300: "#8da2cf",
                    400: "#6783bf",
                    500: "#3d5a9e",
                    600: "#2d4478",
                    700: "#1e2f52",
                    800: "#141f38",
                    900: "#0f172a",
                    950: "#080d18",
                },
                success: {
                    50: "#ecfdf5",
                    500: "#10b981",
                    600: "#059669",
                },
                danger: {
                    50: "#fef2f2",
                    500: "#ef4444",
                    600: "#dc2626",
                },
                warning: {
                    50: "#fffbeb",
                    500: "#f59e0b",
                    600: "#d97706",
                },
            },
            fontFamily: {
                heading: ['"Playfair Display"', 'Georgia', 'serif'],
                sans: ['"Inter"', 'system-ui', '-apple-system', 'sans-serif'],
            },
            boxShadow: {
                'glass': '0 8px 32px 0 rgba(15, 23, 42, 0.12)',
                'glass-lg': '0 16px 48px 0 rgba(15, 23, 42, 0.16)',
                'card': '0 1px 3px rgba(0,0,0,0.06), 0 6px 16px rgba(0,0,0,0.06)',
                'card-hover': '0 4px 12px rgba(0,0,0,0.1), 0 12px 28px rgba(0,0,0,0.1)',
                'glow': '0 0 20px rgba(212, 168, 83, 0.3)',
            },
            backgroundImage: {
                'gradient-radial': 'radial-gradient(var(--tw-gradient-stops))',
                'hero-gradient': 'linear-gradient(135deg, rgba(15,23,42,0.85) 0%, rgba(15,23,42,0.6) 50%, rgba(15,23,42,0.4) 100%)',
            },
            animation: {
                'fade-in': 'fadeIn 0.5s ease-out',
                'fade-in-up': 'fadeInUp 0.6s ease-out',
                'slide-down': 'slideDown 0.3s ease-out',
                'scale-in': 'scaleIn 0.3s ease-out',
                'pulse-soft': 'pulseSoft 2s ease-in-out infinite',
                'shimmer': 'shimmer 2s linear infinite',
                'count-down': 'countDown linear',
            },
            keyframes: {
                fadeIn: {
                    '0%': { opacity: '0' },
                    '100%': { opacity: '1' },
                },
                fadeInUp: {
                    '0%': { opacity: '0', transform: 'translateY(20px)' },
                    '100%': { opacity: '1', transform: 'translateY(0)' },
                },
                slideDown: {
                    '0%': { opacity: '0', transform: 'translateY(-10px)' },
                    '100%': { opacity: '1', transform: 'translateY(0)' },
                },
                scaleIn: {
                    '0%': { opacity: '0', transform: 'scale(0.95)' },
                    '100%': { opacity: '1', transform: 'scale(1)' },
                },
                pulseSoft: {
                    '0%, 100%': { opacity: '1' },
                    '50%': { opacity: '0.7' },
                },
                shimmer: {
                    '0%': { backgroundPosition: '-200% 0' },
                    '100%': { backgroundPosition: '200% 0' },
                },
            },
            backdropBlur: {
                xs: '2px',
            },
        },
    },
    plugins: [],
};

export default config;