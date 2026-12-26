import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertCircle,
  ArrowRight,
  Bot,
  CheckCircle2,
  Code2,
  GitBranch,
  Info,
  Loader2,
  RefreshCw,
  ShieldCheck,
  Sparkles,
  UserCheck,
} from 'lucide-react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import StatusBadge from '../components/common/StatusBadge';
import { profileService } from '../services/profileService';
import { useToast } from '../context/ToastContext';
import {
  PLATFORM_LABELS,
  PLATFORM_PHASES,
  extractApiError,
  formatCategoryLabel,
  formatRelativeTime,
} from '../utils/constants';

export default function DashboardPage() {
  const [summary, setSummary] = useState(null);
  const [loading, setLoading] = useState(true);
  const [syncing, setSyncing] = useState(false);
  const [error, setError] = useState('');
  const toast = useToast();

  const loadSummary = useCallback(async () => {
    setError('');
    try {
      const data = await profileService.getDashboardSummary();
      setSummary(data);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load dashboard summary.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadSummary();
  }, [loadSummary]);

  const handleManualSync = async () => {
    setSyncing(true);
    try {
      const res = await profileService.triggerSync();
      toast.info(res.message);
      await loadSummary();
    } catch (err) {
      toast.error(extractApiError(err, 'Sync check failed.'));
    } finally {
      setSyncing(false);
    }
  };

  if (loading) {
    return (
      <div className="space-y-6">
        <div className="h-16 w-2/3 animate-pulse rounded-xl bg-surface" />
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {[1, 2, 3, 4].map((i) => (
            <div key={i} className="h-28 animate-pulse rounded-xl border border-line bg-surface" />
          ))}
        </div>
        <div className="h-72 animate-pulse rounded-xl border border-line bg-surface" />
      </div>
    );
  }

  if (error || !summary) {
    return (
      <div className="ds-card flex flex-col items-center justify-center p-12 text-center">
        <AlertCircle className="h-8 w-8 text-rose-500" />
        <h2 className="mt-3 text-base font-semibold text-ink">Unable to load dashboard</h2>
        <p className="mt-1 max-w-md text-sm text-ink-secondary">{error}</p>
        <button onClick={loadSummary} className="ds-btn-primary mt-5">
          <RefreshCw className="h-4 w-4" />
          Retry
        </button>
      </div>
    );
  }

  const skillChartData = Object.entries(summary.skillsByCategory || {}).map(([key, count]) => ({
    category: formatCategoryLabel(key).replace(' Development', '').replace(' Management', ''),
    count,
  }));

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-ink">
            Welcome, {summary.fullName || summary.username}
          </h1>
          <p className="mt-1 text-sm text-ink-secondary">
            Target role: <span className="font-medium text-ink">{summary.targetRole}</span>
            <span className="mx-2 text-line-strong">·</span>
            Last checked: <span className="font-mono text-xs">{formatRelativeTime(summary.lastSyncedAt)}</span>
          </p>
        </div>

        <div className="flex items-center gap-2.5">
          <StatusBadge variant={summary.aiServiceOnline ? 'success' : 'warning'} dot>
            AI Service: {summary.aiServiceOnline ? `Online (${summary.aiProvider})` : 'Offline'}
          </StatusBadge>
          <button onClick={handleManualSync} disabled={syncing} className="ds-btn-secondary py-2 text-xs">
            {syncing ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <RefreshCw className="h-3.5 w-3.5" />}
            Sync check
          </button>
        </div>
      </div>

      {/* KPI Cards */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="ds-card p-5">
          <div className="flex items-center justify-between text-xs text-ink-muted">
            <span>Profile Completeness</span>
            <UserCheck className="h-4 w-4 text-accent" />
          </div>
          <div className="mt-3 flex items-baseline gap-2">
            <span className="text-2xl font-semibold tracking-tight text-ink">
              {summary.profileCompletenessPercent}%
            </span>
            <span className="text-xs text-ink-muted">verified locally</span>
          </div>
          <div className="mt-3 h-1.5 w-full overflow-hidden rounded-full bg-elevated">
            <div
              className="h-full rounded-full bg-accent transition-all duration-300"
              style={{ width: `${summary.profileCompletenessPercent}%` }}
            />
          </div>
        </div>

        <div className="ds-card p-5">
          <div className="flex items-center justify-between text-xs text-ink-muted">
            <span>Declared Skills</span>
            <Sparkles className="h-4 w-4 text-emerald-500" />
          </div>
          <div className="mt-3 flex items-baseline gap-2">
            <span className="text-2xl font-semibold tracking-tight text-ink">
              {summary.totalSelfReportedSkills}
            </span>
            <span className="text-xs text-ink-muted">self-reported</span>
          </div>
          <Link to="/profile" className="mt-3 inline-flex items-center gap-1 text-xs font-medium text-accent hover:underline">
            Manage skills <ArrowRight className="h-3 w-3" />
          </Link>
        </div>

        <div className="ds-card p-5">
          <div className="flex items-center justify-between text-xs text-ink-muted">
            <span>GitHub Analytics</span>
            <GitBranch className="h-4 w-4 text-accent" />
          </div>
          {summary.githubDataAvailable ? (
            <>
              <div className="mt-3 flex items-baseline gap-2">
                <span className="text-2xl font-semibold tracking-tight text-ink">
                  {summary.githubRepoCount}
                </span>
                <span className="text-xs text-ink-muted">
                  repos · {summary.githubTotalStars}★ · {summary.githubCommitsLast30Days} commits (30d)
                </span>
              </div>
              <Link to="/github" className="mt-3 inline-flex items-center gap-1 text-xs font-medium text-accent hover:underline">
                View analytics <ArrowRight className="h-3 w-3" />
              </Link>
            </>
          ) : (
            <>
              <div className="mt-3">
                <StatusBadge variant="neutral" dot>Not Connected</StatusBadge>
              </div>
              <Link to="/github" className="mt-3 inline-flex items-center gap-1 text-xs font-medium text-accent hover:underline">
                Connect GitHub <ArrowRight className="h-3 w-3" />
              </Link>
            </>
          )}
        </div>

        <div className="ds-card p-5">
          <div className="flex items-center justify-between text-xs text-ink-muted">
            <span>Coding Platforms</span>
            <Code2 className="h-4 w-4 text-emerald-500" />
          </div>
          {summary.codingStatsAvailable ? (
            <>
              <div className="mt-3 flex items-baseline gap-2">
                <span className="text-2xl font-semibold tracking-tight text-ink">
                  {summary.totalProblemsSolved}
                </span>
                <span className="text-xs text-ink-muted">
                  solved{summary.highestCodingRating ? ` · peak ${summary.highestCodingRating}` : ''}
                </span>
              </div>
              <Link to="/platforms" className="mt-3 inline-flex items-center gap-1 text-xs font-medium text-accent hover:underline">
                View coding stats <ArrowRight className="h-3 w-3" />
              </Link>
            </>
          ) : (
            <>
              <div className="mt-3">
                <StatusBadge variant="neutral" dot>
                  {summary.connectedPlatformsCount} / {summary.platformStatuses?.length || 5} Connected
                </StatusBadge>
              </div>
              <Link to="/platforms" className="mt-3 inline-flex items-center gap-1 text-xs font-medium text-accent hover:underline">
                Connect platforms <ArrowRight className="h-3 w-3" />
              </Link>
            </>
          )}
        </div>
      </div>

      {/* Main grid */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        {/* Skills distribution chart */}
        <div className="ds-card p-6 lg:col-span-2">
          <div className="mb-5 flex items-center justify-between">
            <div>
              <h2 className="text-sm font-semibold text-ink">Self-Reported Skill Coverage</h2>
              <p className="mt-0.5 text-xs text-ink-muted">
                Real counts from your DevScope profile database — evidence scores unlock in Phase 4.
              </p>
            </div>
            <Link to="/profile" className="text-xs font-medium text-accent hover:underline">
              + Add skills
            </Link>
          </div>

          {skillChartData.length === 0 ? (
            <div className="flex h-60 flex-col items-center justify-center rounded-xl border border-dashed border-line-strong bg-canvas/50 px-6 text-center">
              <Sparkles className="h-7 w-7 text-ink-muted" />
              <p className="mt-3 text-sm font-medium text-ink">No skills added yet</p>
              <p className="mt-1 max-w-sm text-xs text-ink-secondary">
                Add your current languages, frameworks, and tools from the canonical catalog to visualize your baseline profile.
              </p>
              <Link to="/profile" className="ds-btn-primary mt-4 py-2 text-xs">
                Add your skills
              </Link>
            </div>
          ) : (
            <div className="h-64 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={skillChartData} margin={{ top: 8, right: 12, left: -16, bottom: 20 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="var(--border-line)" vertical={false} />
                  <XAxis
                    dataKey="category"
                    tick={{ fill: 'var(--text-muted)', fontSize: 11 }}
                    axisLine={{ stroke: 'var(--border-line)' }}
                    tickLine={false}
                    interval={0}
                    angle={-18}
                    textAnchor="end"
                  />
                  <YAxis
                    allowDecimals={false}
                    tick={{ fill: 'var(--text-muted)', fontSize: 11 }}
                    axisLine={false}
                    tickLine={false}
                  />
                  <Tooltip
                    cursor={{ fill: 'var(--accent-soft)' }}
                    contentStyle={{
                      backgroundColor: 'var(--bg-surface)',
                      border: '1px solid var(--border-strong)',
                      borderRadius: '0.5rem',
                      fontSize: '12px',
                      color: 'var(--text-primary)',
                    }}
                  />
                  <Bar dataKey="count" name="Skills" fill="#6366f1" radius={[6, 6, 0, 0]} maxBarSize={44} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>

        {/* Platform connection status */}
        <div className="ds-card p-6">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-sm font-semibold text-ink">Platform Integrations</h2>
            <ShieldCheck className="h-4 w-4 text-ink-muted" />
          </div>
          <div className="space-y-3">
            {(summary.platformStatuses || []).map((acc) => (
              <div
                key={acc.platform}
                className="flex items-center justify-between rounded-lg border border-line bg-canvas/60 px-3.5 py-2.5"
              >
                <div className="min-w-0">
                  <div className="flex items-center gap-2">
                    <span className="text-xs font-medium text-ink">
                      {PLATFORM_LABELS[acc.platform] || acc.platform}
                    </span>
                    <span className="rounded bg-elevated px-1.5 py-0.5 font-mono text-[9px] text-ink-muted">
                      {PLATFORM_PHASES[acc.platform] || 'Planned'}
                    </span>
                  </div>
                  <div className="truncate font-mono text-[11px] text-ink-muted">
                    {acc.username ? `@${acc.username}` : 'No handle saved'}
                  </div>
                </div>
                <StatusBadge variant={acc.connectionStatus === 'CONNECTED' ? 'success' : 'neutral'}>
                  {acc.connectionStatus === 'CONNECTED' ? 'Connected' : 'Pending'}
                </StatusBadge>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Bottom row: Integrity notices + Sync audit history */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="ds-card p-6">
          <div className="mb-3 flex items-center gap-2">
            <Info className="h-4 w-4 text-accent" />
            <h2 className="text-sm font-semibold text-ink">Data Integrity & Phase Status</h2>
          </div>
          <ul className="space-y-2.5">
            {(summary.dataIntegrityNotices || []).map((note, idx) => (
              <li key={idx} className="flex items-start gap-2.5 text-xs leading-relaxed text-ink-secondary">
                <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-emerald-500" />
                <span>{note}</span>
              </li>
            ))}
            <li className="flex items-start gap-2.5 text-xs leading-relaxed text-ink-secondary">
              <Bot className="mt-0.5 h-3.5 w-3.5 shrink-0 text-accent" />
              <span>
                FastAPI AI service status:{' '}
                <strong className="text-ink">
                  {summary.aiServiceOnline ? `Online (provider: ${summary.aiProvider})` : 'Not reachable'}
                </strong>
                . Start <code className="font-mono text-[11px]">ai-service/</code> on port 8001 to verify live microservice health.
              </span>
            </li>
          </ul>
        </div>

        <div className="ds-card p-6">
          <h2 className="mb-3 text-sm font-semibold text-ink">Recent Sync History</h2>
          {(summary.recentSyncs || []).length === 0 ? (
            <div className="rounded-lg border border-dashed border-line-strong bg-canvas/50 px-4 py-8 text-center text-xs text-ink-muted">
              No sync checks run yet. Click <strong>Sync check</strong> above to record an audit entry.
            </div>
          ) : (
            <div className="divide-y divide-line">
              {summary.recentSyncs.slice(0, 5).map((log) => (
                <div key={log.id} className="flex items-start justify-between gap-3 py-2.5">
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <span className="font-mono text-[11px] font-medium text-ink">{log.source}</span>
                      <StatusBadge variant="neutral">{log.status}</StatusBadge>
                    </div>
                    <p className="mt-0.5 truncate text-xs text-ink-muted">{log.message}</p>
                  </div>
                  <span className="shrink-0 font-mono text-[10px] text-ink-muted">
                    {formatRelativeTime(log.startedAt)}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
