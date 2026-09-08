"use client";

import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from "react";

interface ToastItem {
    id: number;
    type: "success" | "error" | "info";
    message: string;
}

interface ToastContextValue {
    toast: (type: ToastItem["type"], message: string) => void;
}

const ToastContext = createContext<ToastContextValue | undefined>(undefined);

let toastId = 0;

export function ToastProvider({ children }: { children: ReactNode }) {
    const [toasts, setToasts] = useState<ToastItem[]>([]);

    const toast = useCallback((type: ToastItem["type"], message: string) => {
        const id = ++toastId;
        setToasts((prev) => [...prev, { id, type, message }]);
    }, []);

    const removeToast = useCallback((id: number) => {
        setToasts((prev) => prev.filter((t) => t.id !== id));
    }, []);

    return (
        <ToastContext.Provider value={{ toast }}>
            {children}
            {/* Toast container */}
            <div className="fixed bottom-6 right-6 z-[100] flex flex-col gap-3">
                {toasts.map((t) => (
                    <ToastMessage key={t.id} item={t} onClose={removeToast} />
                ))}
            </div>
        </ToastContext.Provider>
    );
}

function ToastMessage({ item, onClose }: { item: ToastItem; onClose: (id: number) => void }) {
    useEffect(() => {
        const timer = setTimeout(() => onClose(item.id), 4000);
        return () => clearTimeout(timer);
    }, [item.id, onClose]);

    const colors = {
        success: "bg-success-50 border-success-500 text-success-600",
        error: "bg-danger-50 border-danger-500 text-danger-600",
        info: "bg-blue-50 border-blue-500 text-blue-600",
    };

    const icons = {
        success: "✓",
        error: "✕",
        info: "ℹ",
    };

    return (
        <div
            className={`animate-slide-down flex items-center gap-3 rounded-xl border-l-4 px-5 py-3.5 shadow-glass ${colors[item.type]}`}
        >
            <span className="text-lg font-bold">{icons[item.type]}</span>
            <p className="text-sm font-medium">{item.message}</p>
            <button
                onClick={() => onClose(item.id)}
                className="ml-4 text-lg opacity-50 hover:opacity-100 transition-opacity"
            >
                ×
            </button>
        </div>
    );
}

export function useToast() {
    const ctx = useContext(ToastContext);
    if (!ctx) throw new Error("useToast() phải được gọi bên trong <ToastProvider>");
    return ctx;
}
