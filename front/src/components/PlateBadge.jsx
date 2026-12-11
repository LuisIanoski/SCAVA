export function PlateBadge({ plate, size = 'md' }) {
  const sizes = {
    sm: 'text-xs px-2 py-0.5',
    md: 'text-sm px-2.5 py-1',
    lg: 'text-lg px-3.5 py-1.5',
  };

  return (
    <span
      className={`inline-flex items-center font-mono-plate font-bold tracking-wider uppercase rounded border shadow-xs select-all bg-[var(--bg-main)] text-[var(--text-primary)] border-[var(--border-subtle)] ${sizes[size] || sizes.md}`}
    >
      <span className="w-1.5 h-3.5 rounded-xs bg-[#0D9488] dark:bg-[#2DD4BF] mr-2 shrink-0" aria-hidden="true" />
      {plate || '—'}
    </span>
  );
}
