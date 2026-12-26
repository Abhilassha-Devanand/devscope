import { useCallback, useEffect, useState } from 'react';
import {
  CheckCircle2,
  GitBranch,
  History,
  Info,
  Loader2,
  Sparkles,
  Trash2,
  Users,
} from 'lucide-react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  PolarAngleAxis,
  PolarGrid,
  Radar,
  RadarChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import StatusBadge from '../components/common/StatusBadge';
import { compareService } from '../services/compareService';
import { useToast } from '../context/ToastContext';
import { extractApiError, formatRelativeTime } from '../utils/constants';

export default function CompareDevelopersPage() {
  const [targetType, setTargetType] = useState('GITHUB');
  const [identifier, setIdentifier] = useState('');
  const [running, setRunning] = useState(false);
  const [result, setResult] = useState(null);
  const [publicUsers, setPublicUsers] = useState([]);
  const [history, setHistory] = useState([]);
  const toast = useToast();

  const loadMeta = useCallback(async () => {
    try {
      const [pub, hist] = await Promise.all([
        compareService.getPublicUsers(),
        compareService.getHistory(),
      ]);
      setPublicUsers(pub || []);
      setHistory(hist || []);
    } catch {
      // Non-blocking
    }
  }, []);

  useEffect(() => {
    loadMeta();
  }, [loadMeta]);

  const handleCompare = async (e) => {
    e.preventDefault();
    if (!identifier.trim()) return;
    setRunning(true);
    try {
      const data = await compareService.compare(targetType, identifier.trim());
      setResult(data);
      toast.success(`Compared against ${data.peer?.label || identifier}!`);
      await loadMeta();
    } catch (err) {
      toast.error(extractApiError(err, 'Comparison failed.'));
    } finally {
      setRunning(false);
    }
  };

  const handleLoadSaved = async (id) => {
    try {
      const data = await compareService.getSaved(id);
      setResult(data);
    } catch (err) {
      toast.error(extractApiError(err, 'Could not load saved comparison.'));
    }
  };

  const handleDeleteSaved = async (id, e) => {
    e.stopPropagation();
    try {
      await compareService.remove(id);
      setHistory((prev) => prev.filter((h) => h.id !== id));
      if (result?.comparisonId === id) setResult(null);
      toast.info('Comparison removed.');
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const me = result?.currentUser;
  const peer = result?.peer;
  const analysis = result?.analysis;

  const sideBySideBars = result
    ? [
        { metric: 'Non-Fork Repos', You: me?.non_fork_repos || 0, Peer: peer?.non_fork_repos || 0 },
        { metric: 'Languages', You: (me?.languages || []).length, Peer: (peer?.languages || []).length },
        { metric: 'Tech Signals', You: (me?.technologies || []).length, Peer: (peer?.technologies || []).length },
        { metric: 'Strong Docs', You: me?.strong_docs_count || 0, Peer: peer?.strong_docs_count || 0 },
      ]
    : [];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-ink">Developer Comparison</h1>
        <p className="mt-1 text-sm text-ink-secondary">
          Compare your engineering footprint fairly against a public GitHub username or opted-in DevScope peer.
        </p>
      </div>

      {/* Comparison Form */}
      <div className="ds-card p-6">
        <div className="mb-4 flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => { setTargetType('GITHUB'); setIdentifier(''); }}
            className={`inline-flex items-center gap-2 rounded-lg border px-3.5 py-2 text-xs font-medium transition ${
              targetType === 'GITHUB'
                ? 'border-accent bg-accent-soft text-accent'
                : 'border-line bg-canvas text-ink-secondary hover:bg-elevated'
            }`}
          >
            <GitBranch className="h-3.5 w-3.5" /> Public GitHub Username
          </button>
          <button
            type="button"
            onClick={() => { setTargetType('DEVSCOPE'); setIdentifier(''); }}
            className={`inline-flex items-center gap-2 rounded-lg border px-3.5 py-2 text-xs font-medium transition ${
              targetType === 'DEVSCOPE'
                ? 'border-accent bg-accent-soft text-accent'
                : 'border-line bg-canvas text-ink-secondary hover:bg-elevated'
            }`}
          >
            <Users className="h-3.5 w-3.5" /> Public DevScope User ({publicUsers.length})
          </button>
        </div>

        <form onSubmit={handleCompare} className="flex flex-col gap-3 sm:flex-row">
          {targetType === 'DEVSCOPE' && publicUsers.length > 0 ? (
            <select
              className="ds-input font-mono text-sm"
              value={identifier}
              onChange={(e) => setIdentifier(e.target.value)}
              required
            >
              <option value="">Select an opted-in public DevScope developer…</option>
              {publicUsers.map((u) => (
                <option key={u.username} value={u.username}>
                  @{u.username} — {u.fullName || u.targetRole}
                </option>
              ))}
            </select>
          ) : (
            <input
              type="text"
              className="ds-input font-mono text-sm"
              placeholder={
                targetType === 'GITHUB'
                  ? 'e.g. octocat, torvalds, or peer username'
                  : 'Enter DevScope public username (must opt-in)'
              }
              value={identifier}
              onChange={(e) => setIdentifier(e.target.value)}
              required
            />
          )}
          <button type="submit" disabled={running || !identifier.trim()} className="ds-btn-primary shrink-0">
            {running ? <Loader2 className="h-4 w-4 animate-spin" /> : <Sparkles className="h-4 w-4" />}
            {running ? 'Comparing…' : 'Compare Profiles'}
          </button>
        </form>
        {targetType === 'DEVSCOPE' && publicUsers.length === 0 && (
          <p className="mt-2.5 text-xs text-ink-muted">
            No other DevScope users have opted in to public comparison yet. Toggle <strong>Allow public comparison</strong> in your Profile to become discoverable.
          </p>
        )}
      </div>

      {/* Results */}
      {result && analysis && (
        <>
          {/* Summary */}
          <div className="ds-card p-5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <Sparkles className="h-4 w-4 text-accent" />
                <h2 className="text-sm font-semibold text-ink">AI Comparison Summary</h2>
              </div>
              <StatusBadge variant="neutral">{result.targetType}</StatusBadge>
            </div>
            <p className="mt-2 text-sm leading-relaxed text-ink-secondary">{analysis.summary}</p>
          </div>

          {/* Side-by-side stat cards */}
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
            {[
              { title: 'You', data: me, accent: 'border-accent/40' },
              { title: 'Peer', data: peer, accent: 'border-cyan-500/40' },
            ].map((side) => (
              <div key={side.title} className={`ds-card border-t-2 ${side.accent} p-5`}>
                <div className="flex items-center justify-between">
                  <div>
                    <span className="text-[10px] font-semibold uppercase tracking-wider text-ink-muted">{side.title}</span>
                    <h3 className="font-mono text-base font-semibold text-ink">{side.data?.label}</h3>
                  </div>
                  <StatusBadge variant={side.title === 'You' ? 'accent' : 'neutral'}>
                    {side.data?.source === 'GITHUB_PUBLIC' ? 'GitHub Public' : side.data?.target_role || 'DevScope'}
                  </StatusBadge>
                </div>
                <div className="mt-4 grid grid-cols-4 gap-2 text-center">
                  <div className="rounded-lg bg-canvas/60 p-2.5">
                    <div className="text-[10px] text-ink-muted">Repos</div>
                    <div className="font-mono text-sm font-semibold text-ink">{side.data?.non_fork_repos ?? 0}</div>
                  </div>
                  <div className="rounded-lg bg-canvas/60 p-2.5">
                    <div className="text-[10px] text-ink-muted">Stars</div>
                    <div className="font-mono text-sm font-semibold text-ink">{side.data?.stars_total ?? 0}</div>
                  </div>
                  <div className="rounded-lg bg-canvas/60 p-2.5">
                    <div className="text-[10px] text-ink-muted">Langs</div>
                    <div className="font-mono text-sm font-semibold text-ink">{(side.data?.languages || []).length}</div>
                  </div>
                  <div className="rounded-lg bg-canvas/60 p-2.5">
                    <div className="text-[10px] text-ink-muted">Solved</div>
                    <div className="font-mono text-sm font-semibold text-ink">
                      {side.data?.coding_available ? side.data?.problems_solved : '—'}
                    </div>
                  </div>
                </div>
              </div>
            ))}
          </div>

          {/* Charts */}
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
            <div className="ds-card p-6">
              <h2 className="text-sm font-semibold text-ink">Multi-Dimension Comparison</h2>
              <p className="mt-0.5 text-xs text-ink-muted">Normalized 0–100 evidence axes (unavailable DSA reads 0, not weak)</p>
              <div className="mt-4 h-72 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <RadarChart data={analysis.radar_dimensions || []}>
                    <PolarGrid stroke="var(--border-line)" />
                    <PolarAngleAxis dataKey="dimension" tick={{ fill: 'var(--text-secondary)', fontSize: 11 }} />
                    <Radar name={me?.label || 'You'} dataKey="you" stroke="#6366f1" fill="#6366f1" fillOpacity={0.35} />
                    <Radar name={peer?.label || 'Peer'} dataKey="peer" stroke="#06b6d4" fill="#06b6d4" fillOpacity={0.28} />
                    <Legend wrapperStyle={{ fontSize: '12px' }} />
                    <Tooltip
                      contentStyle={{
                        backgroundColor: 'var(--bg-surface)',
                        border: '1px solid var(--border-strong)',
                        borderRadius: '0.5rem',
                        fontSize: '12px',
                      }}
                    />
                  </RadarChart>
                </ResponsiveContainer>
              </div>
            </div>

            <div className="ds-card p-6">
              <h2 className="text-sm font-semibold text-ink">Side-by-Side Footprint</h2>
              <p className="mt-0.5 text-xs text-ink-muted">Repository diversity, languages, and detected tooling</p>
              <div className="mt-4 h-72 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={sideBySideBars} margin={{ top: 10, right: 12, left: -16, bottom: 8 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="var(--border-line)" vertical={false} />
                    <XAxis dataKey="metric" tick={{ fill: 'var(--text-muted)', fontSize: 11 }} tickLine={false} />
                    <YAxis allowDecimals={false} tick={{ fill: 'var(--text-muted)', fontSize: 11 }} axisLine={false} tickLine={false} />
                    <Legend wrapperStyle={{ fontSize: '12px' }} />
                    <Tooltip
                      contentStyle={{
                        backgroundColor: 'var(--bg-surface)',
                        border: '1px solid var(--border-strong)',
                        borderRadius: '0.5rem',
                        fontSize: '12px',
                      }}
                    />
                    <Bar dataKey="You" fill="#6366f1" radius={[6, 6, 0, 0]} />
                    <Bar dataKey="Peer" fill="#06b6d4" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>
          </div>

          {/* 3-Column Qualitative Breakdown */}
          <div className="grid grid-cols-1 gap-4 lg:grid-cols-3">
            <div className="ds-card p-5">
              <h3 className="mb-3 text-xs font-semibold uppercase tracking-wider text-emerald-500">
                Where You Are Stronger
              </h3>
              <ul className="space-y-2 text-xs leading-relaxed text-ink-secondary">
                {(analysis.your_strengths || []).map((s, i) => (
                  <li key={i} className="flex items-start gap-2">
                    <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-emerald-500" />
                    <span>{s}</span>
                  </li>
                ))}
              </ul>
            </div>

            <div className="ds-card p-5">
              <h3 className="mb-3 text-xs font-semibold uppercase tracking-wider text-cyan-400">
                Where Peer Shows More Evidence
              </h3>
              <ul className="space-y-2 text-xs leading-relaxed text-ink-secondary">
                {(analysis.peer_strengths || []).map((s, i) => (
                  <li key={i}>• {s}</li>
                ))}
              </ul>
            </div>

            <div className="ds-card p-5">
              <h3 className="mb-3 text-xs font-semibold uppercase tracking-wider text-accent">
                Recommended Learning Areas
              </h3>
              <ul className="space-y-2 text-xs leading-relaxed text-ink-secondary">
                {(analysis.recommended_learning_areas || []).map((s, i) => (
                  <li key={i}>• {s}</li>
                ))}
              </ul>
            </div>
          </div>

          {/* Skill overlap chips */}
          <div className="ds-card grid grid-cols-1 gap-4 p-5 md:grid-cols-3">
            <div>
              <div className="mb-2 text-[11px] font-medium uppercase tracking-wider text-ink-muted">Shared Languages</div>
              <div className="flex flex-wrap gap-1.5">
                {(analysis.shared_languages || []).length > 0
                  ? analysis.shared_languages.map((l) => <StatusBadge key={l} variant="success">{l}</StatusBadge>)
                  : <span className="text-xs text-ink-muted">None detected</span>}
              </div>
            </div>
            <div>
              <div className="mb-2 text-[11px] font-medium uppercase tracking-wider text-ink-muted">Peer-Only Languages</div>
              <div className="flex flex-wrap gap-1.5">
                {(analysis.peer_unique_languages || []).length > 0
                  ? analysis.peer_unique_languages.map((l) => <StatusBadge key={l} variant="accent">{l}</StatusBadge>)
                  : <span className="text-xs text-ink-muted">None</span>}
              </div>
            </div>
            <div>
              <div className="mb-2 text-[11px] font-medium uppercase tracking-wider text-ink-muted">Peer-Only Tech</div>
              <div className="flex flex-wrap gap-1.5">
                {(analysis.peer_unique_technologies || []).length > 0
                  ? analysis.peer_unique_technologies.map((t) => <StatusBadge key={t} variant="neutral">{t}</StatusBadge>)
                  : <span className="text-xs text-ink-muted">None</span>}
              </div>
            </div>
          </div>

          {/* Fairness notes */}
          <div className="ds-card space-y-1.5 p-5">
            <div className="flex items-center gap-2 text-xs font-semibold text-ink">
              <Info className="h-4 w-4 text-accent" /> Comparison Fairness Notes
            </div>
            {(analysis.fairness_notes || []).map((n, i) => (
              <p key={i} className="text-xs text-ink-secondary">• {n}</p>
            ))}
          </div>
        </>
      )}

      {/* Saved History */}
      {history.length > 0 && (
        <div className="ds-card p-5">
          <div className="mb-3 flex items-center gap-2 text-sm font-semibold text-ink">
            <History className="h-4 w-4 text-ink-muted" /> Saved Comparisons
          </div>
          <div className="divide-y divide-line">
            {history.map((h) => (
              <div
                key={h.id}
                onClick={() => handleLoadSaved(h.id)}
                className="flex cursor-pointer items-center justify-between gap-3 py-2.5 transition hover:bg-elevated/40"
              >
                <div className="min-w-0">
                  <div className="flex items-center gap-2">
                    <span className="font-mono text-xs font-medium text-ink">@{h.identifier}</span>
                    <StatusBadge variant="neutral">{h.targetType}</StatusBadge>
                  </div>
                  <p className="mt-0.5 truncate text-xs text-ink-muted">{h.summary}</p>
                </div>
                <div className="flex shrink-0 items-center gap-2">
                  <span className="font-mono text-[10px] text-ink-muted">{formatRelativeTime(h.createdAt)}</span>
                  <button
                    onClick={(e) => handleDeleteSaved(h.id, e)}
                    className="rounded p-1 text-ink-muted hover:bg-elevated hover:text-rose-500"
                    title="Delete comparison"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
