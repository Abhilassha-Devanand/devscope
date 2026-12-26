import { Link } from 'react-router-dom';
import { ArrowLeft, CheckCircle2, Clock } from 'lucide-react';
import StatusBadge from '../components/common/StatusBadge';

export default function ModulePreviewPage({ title, phase, description, plannedFeatures = [], dataSources = [] }) {
  return (
    <div className="mx-auto max-w-4xl space-y-6">
      <div className="flex items-center justify-between">
        <Link to="/dashboard" className="inline-flex items-center gap-1.5 text-xs font-medium text-ink-secondary hover:text-ink">
          <ArrowLeft className="h-3.5 w-3.5" /> Back to Dashboard
        </Link>
        <StatusBadge variant="accent" dot>
          Scheduled · {phase}
        </StatusBadge>
      </div>

      <div className="ds-card p-8">
        <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-accent-soft text-accent">
          <Clock className="h-5 w-5" />
        </div>
        <h1 className="mt-5 text-2xl font-semibold tracking-tight text-ink">{title}</h1>
        <p className="mt-2 max-w-2xl text-sm leading-relaxed text-ink-secondary">{description}</p>

        <div className="mt-6 rounded-lg border border-line bg-canvas/60 px-4 py-3 text-xs text-ink-secondary">
          <strong className="text-ink">Honesty notice:</strong> In Phase 1, DevScope deliberately displays no fabricated analytics or simulated user scores on this module. Its database tables are already created in MySQL 8 and ready for {phase}.
        </div>

        <div className="mt-6 grid grid-cols-1 gap-6 md:grid-cols-2">
          <div>
            <h2 className="mb-3 text-xs font-semibold uppercase tracking-wider text-ink-muted">
              Planned Capabilities
            </h2>
            <ul className="space-y-2">
              {plannedFeatures.map((feat) => (
                <li key={feat} className="flex items-start gap-2 text-sm text-ink-secondary">
                  <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-accent" />
                  <span>{feat}</span>
                </li>
              ))}
            </ul>
          </div>
          <div>
            <h2 className="mb-3 text-xs font-semibold uppercase tracking-wider text-ink-muted">
              Real Data Sources & Tables
            </h2>
            <div className="flex flex-wrap gap-2">
              {dataSources.map((src) => (
                <span key={src} className="rounded-md border border-line bg-elevated px-2.5 py-1 font-mono text-xs text-ink-secondary">
                  {src}
                </span>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
