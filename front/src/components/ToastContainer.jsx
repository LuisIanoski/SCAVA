import { AlertCircle, CheckCircle2, Info, X } from 'lucide-react';

export function ToastContainer({ toasts, onDismiss }) {
  if (!toasts.length) return null;

  return (
    <div
      className="fixed bottom-4 right-4 z-50 flex flex-col gap-2 max-w-sm w-full pointer-events-none px-4 sm:px-0"
      aria-live="polite"
    >
      {toasts.map((toast) => {
        const isError = toast.type === 'error';
        const isSuccess = toast.type === 'success';

        const Icon = isError ? AlertCircle : isSuccess ? CheckCircle2 : Info;
        const accentBorder = isError
          ? 'border-l-4 border-l-[#DC2626]'
          : isSuccess
            ? 'border-l-4 border-l-[#16A34A]'
            : 'border-l-4 border-l-[var(--accent)]';
        const iconColor = isError
          ? 'text-[#DC2626]'
          : isSuccess
            ? 'text-[#16A34A]'
            : 'text-[var(--accent)]';

        return (
          <div
            key={toast.id}
            className={`pointer-events-auto flex items-start gap-3 p-3.5 rounded-lg bg-[var(--bg-card)] border border-[var(--border-subtle)] shadow-lg text-sm text-[var(--text-primary)] ${accentBorder}`}
            role="status"
          >
            <Icon className={`w-5 h-5 shrink-0 mt-0.5 ${iconColor}`} />
            <div className="flex-1 min-w-0">
              {toast.title && (
                <p className="font-semibold text-xs uppercase tracking-wide mb-0.5">
                  {toast.title}
                </p>
              )}
              <p className="text-[var(--text-secondary)] break-words leading-snug">
                {toast.message}
              </p>
            </div>
            <button
              type="button"
              onClick={() => onDismiss(toast.id)}
              className="text-[var(--text-secondary)] hover:text-[var(--text-primary)] p-0.5 rounded transition-colors cursor-pointer"
              aria-label="Fechar notificação"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        );
      })}
    </div>
  );
}
