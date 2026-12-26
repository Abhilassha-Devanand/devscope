const VARIANTS = {
  neutral: 'border-line bg-elevated text-ink-secondary',
  success: 'border-emerald-500/25 bg-emerald-500/10 text-emerald-500 dark:text-emerald-400',
  warning: 'border-amber-500/25 bg-amber-500/10 text-amber-600 dark:text-amber-400',
  danger: 'border-rose-500/25 bg-rose-500/10 text-rose-600 dark:text-rose-400',
  accent: 'border-accent/25 bg-accent-soft text-accent',
};

export default function StatusBadge({ children, variant = 'neutral', dot = false }) {
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-[11px] font-medium ${VARIANTS[variant] || VARIANTS.neutral}`}
    >
      {dot && <span className="h-1.5 w-1.5 rounded-full bg-current" />}
      {children}
    </span>
  );
}
