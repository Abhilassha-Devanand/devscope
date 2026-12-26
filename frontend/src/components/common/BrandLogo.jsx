import { Terminal } from 'lucide-react';

export default function BrandLogo({ collapsed = false, size = 'md' }) {
  const iconWrap = size === 'sm' ? 'h-7 w-7 rounded-lg' : 'h-8 w-8 rounded-lg';
  const iconSize = size === 'sm' ? 'h-3.5 w-3.5' : 'h-4 w-4';
  return (
    <div className="flex items-center gap-2.5">
      <div className={`flex ${iconWrap} shrink-0 items-center justify-center bg-accent text-white shadow-sm`}>
        <Terminal className={iconSize} />
      </div>
      {!collapsed && (
        <div className="flex items-baseline gap-1.5 leading-none">
          <span className="text-[15px] font-semibold tracking-tight text-ink">DevScope</span>
          <span className="rounded bg-elevated px-1.5 py-0.5 font-mono text-[10px] font-medium text-ink-muted">
            v0.1
          </span>
        </div>
      )}
    </div>
  );
}
