"use client";

import { createContext, useContext, useEffect, useState, type ReactNode } from "react";

export interface SessionUser {
    userId: number;
    email: string;
    role: "ROLE_GUEST" | "ROLE_STAFF" | "ROLE_ADMIN";
    assignedHotelId?: number;
}

interface AuthContextValue {
    user: SessionUser | null;
    loading: boolean;
    /** Goi lai sau khi login/logout thanh cong de dong bo lai trang thai tren toan app */
    reloadSession: () => Promise<void>;
    logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
    const [user, setUser] = useState<SessionUser | null>(null);
    const [loading, setLoading] = useState(true);

    const reloadSession = async () => {
        setLoading(true);
        try {
            const res = await fetch("/api/auth/me", { cache: "no-store" });
            const data: SessionUser | null = await res.json();
            setUser(data);
        } catch {
            setUser(null);
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        reloadSession();
    }, []);

    const logout = async () => {
        await fetch("/api/auth/logout", { method: "POST" });
        setUser(null);
    };

    return (
        <AuthContext.Provider value={{ user, loading, reloadSession, logout }}>
            {children}
        </AuthContext.Provider>
    );
}

export function useAuth() {
    const ctx = useContext(AuthContext);
    if (!ctx) {
        throw new Error("useAuth() phai duoc goi ben trong <AuthProvider>");
    }
    return ctx;
}