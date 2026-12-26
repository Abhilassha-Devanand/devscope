import { useCallback, useEffect, useState } from 'react';
import {
  Award,
  Code2,
  ExternalLink,
  Info,
  Loader2,
  RefreshCw,
  Save,
  TrendingUp,
  Trophy,
  Unplug,
} from 'lucide-react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import StatusBadge from '../components/common/StatusBadge';
import { platformService } from '../services/platformService';
import { useToast } from '../context/ToastContext';
import { PLATFORM_LABELS, extractApiError, formatRelativeTime } from '../utils/constants';

const DIFF_COLORS = {
  Easy: '#10b981',
  Medium: '#f59e0b',
  Hard: '#ef4444',
};

function statusVariant(status) {
  if (status === 'CONNECTED') return 'success';
  if (status === 'PARTIAL_DATA') return 'warning';
  if (status === 'SYNC_FAILED') return 'danger';
  return 'neutral';
}

export default function CodingPlatformsPage() {
  const [summary, setSummary] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busyPlatform, setBusyPlatform] = useState('');

  const [cfHandle, setCfHandle] = useState('');
  const [lcHandle, setLcHandle] = useState('');
  const [gfgInput, setGfgInput] = useState('');
  const [hrInput, setHrInput] = useState('');
  const [openManual, setOpenManual] = useState({ GEEKSFORGEEKS: false, HACKERRANK: false });
  const [manualForms, setManualForms] = useState({
    GEEKSFORGEEKS: { handle: '', problemsSolved: '', codingScore: '', badges: '', certifications: '' },
    HACKERRANK: { handle: '', problemsSolved: '', codingScore: '', badges: '', certifications: '' },
  });

  const toast = useToast();

  const applySummary = useCallback((data) => {
    setSummary(data);
    (data.platforms || []).forEach((p) => {
      if (p.platform === 'CODEFORCES' && p.handle) setCfHandle(p.handle);
      if (p.platform === 'LEETCODE' && p.handle) setLcHandle(p.handle);
      if (p.platform === 'GEEKSFORGEEKS' && p.handle) setGfgInput(p.handle);
      if (p.platform === 'HACKERRANK' && p.handle) setHrInput(p.handle);
      if (p.platform === 'GEEKSFORGEEKS' || p.platform === 'HACKERRANK') {
        setManualForms((prev) => ({
          ...prev,
          [p.platform]: {
            handle: p.handle || '',
            problemsSolved: p.totalSolved ?? '',
            codingScore: p.currentRating ?? '',
            badges: p.rankLabel && p.rankLabel !== 'Self-reported' ? p.rankLabel : '',
            certifications: '',
          },
        }));
      }
    });
  }, []);

  const load = useCallback(async () => {
    try {
      const data = await platformService.getSummary();
      applySummary(data);
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to load coding platforms.'));
    } finally {
      setLoading(false);
    }
  }, [applySummary]);

  useEffect(() => {
    load();
  }, [load]);

  const handleConnectLive = async (platform, handle) => {
    if (!handle.trim()) return;
    setBusyPlatform(platform);
    try {
      let data;
      if (platform === 'CODEFORCES') data = await platformService.connectCodeforces(handle.trim());
      else if (platform === 'LEETCODE') data = await platformService.connectLeetCode(handle.trim());
      else if (platform === 'GEEKSFORGEEKS') data = await platformService.connectGfgLive(handle.trim());
      else data = await platformService.connectHackerRankLive(handle.trim());
      applySummary(data);
      toast.success(`${PLATFORM_LABELS[platform]} synced successfully!`);
    } catch (err) {
      toast.error(extractApiError(err, `Could not sync ${PLATFORM_LABELS[platform]}.`));
      await load();
    } finally {
      setBusyPlatform('');
    }
  };

  const handleSaveManual = async (platform, e) => {
    e.preventDefault();
    const form = manualForms[platform];
    const effectiveHandle = (form.handle || (platform === 'GEEKSFORGEEKS' ? gfgInput : hrInput)).trim();
    if (!effectiveHandle) {
      toast.error('Please enter a profile link or username first.');
      return;
    }
    setBusyPlatform(platform);
    try {
      const data = await platformService.saveManual(platform, {
        handle: effectiveHandle,
        problemsSolved: form.problemsSolved === '' ? 0 : Number(form.problemsSolved),
        codingScore: form.codingScore === '' ? null : Number(form.codingScore),
        badges: form.badges.trim() || null,
        certifications: form.certifications.trim() || null,
      });
      applySummary(data);
      toast.success(`${PLATFORM_LABELS[platform]} self-reported profile saved.`);
    } catch (err) {
      toast.error(extractApiError(err, `Failed to save ${PLATFORM_LABELS[platform]}.`));
    } finally {
      setBusyPlatform('');
    }
  };

  const handleResync = async (platform) => {
    setBusyPlatform(platform);
    try {
      const data = await platformService.resync(platform);
      applySummary(data);
      toast.success(`${PLATFORM_LABELS[platform]} refreshed.`);
    } catch (err) {
      toast.error(extractApiError(err, 'Refresh failed.'));
    } finally {
      setBusyPlatform('');
    }
  };

  const handleDisconnect = async (platform) => {
    setBusyPlatform(platform);
    try {
      await platformService.disconnect(platform);
      toast.info(`${PLATFORM_LABELS[platform]} disconnected.`);
      await load();
    } catch (err) {
      toast.error(extractApiError(err, 'Could not disconnect platform.'));
    } finally {
      setBusyPlatform('');
    }
  };

  const updateManual = (platform, key, val) =>
    setManualForms((prev) => ({
      ...prev,
      [platform]: { ...prev[platform], [key]: val },
    }));

  if (loading) {
    return (
      <div className="space-y-6">
        <div className="h-14 w-1/2 animate-pulse rounded-xl bg-surface" />
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {[1, 2, 3, 4].map((i) => (
            <div key={i} className="h-28 animate-pulse rounded-xl border border-line bg-surface" />
          ))}
        </div>
      </div>
    );
  }

  const difficultyData = [
    { name: 'Easy', count: summary?.easySolved || 0 },
    { name: 'Medium', count: summary?.mediumSolved || 0 },
    { name: 'Hard', count: summary?.hardSolved || 0 },
  ];
  const hasDifficulty = difficultyData.some((d) => d.count > 0);
  const cfHistory = summary?.codeforcesRatingHistory || [];
  const topicData = summary?.aggregatedTopics || [];

  const getPlatform = (name) => (summary?.platforms || []).find((p) => p.platform === name);
  const cf = getPlatform('CODEFORCES');
  const lc = getPlatform('LEETCODE');

  return (
    <div className="space-y-6">
      {/* Header */}
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-ink">Coding Platform Intelligence</h1>
        <p className="mt-1 text-sm text-ink-secondary">
          Live competitive programming integrations for Codeforces & LeetCode, plus honest self-reported tracking for GeeksforGeeks & HackerRank.
        </p>
      </div>

      {/* Unified KPI Strip */}
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        <div className="ds-card p-5">
          <div className="flex items-center justify-between text-xs text-ink-muted">
            <span>Total Problems Solved</span>
            <Code2 className="h-4 w-4 text-accent" />
          </div>
          <div className="mt-2.5 text-2xl font-semibold tracking-tight text-ink">
            {summary?.totalProblemsSolved || 0}
          </div>
          <div className="mt-1 text-[11px] text-ink-muted">
            {summary?.connectedCount || 0} / 4 platforms tracked
          </div>
        </div>

        <div className="ds-card p-5">
          <div className="flex items-center justify-between text-xs text-ink-muted">
            <span>Difficulty Split (LeetCode)</span>
            <Award className="h-4 w-4 text-emerald-500" />
          </div>
          <div className="mt-2.5 flex items-baseline gap-2.5 font-mono text-sm font-semibold">
            <span className="text-emerald-500">E:{summary?.easySolved || 0}</span>
            <span className="text-amber-500">M:{summary?.mediumSolved || 0}</span>
            <span className="text-rose-500">H:{summary?.hardSolved || 0}</span>
          </div>
          <div className="mt-1 text-[11px] text-ink-muted">only counted where exposed</div>
        </div>

        <div className="ds-card p-5">
          <div className="flex items-center justify-between text-xs text-ink-muted">
            <span>Highest Rating</span>
            <TrendingUp className="h-4 w-4 text-cyan-400" />
          </div>
          <div className="mt-2.5 text-2xl font-semibold tracking-tight text-ink">
            {summary?.highestRating ?? '—'}
          </div>
          <div className="mt-1 text-[11px] text-ink-muted">
            {summary?.highestRatingPlatform ? PLATFORM_LABELS[summary.highestRatingPlatform] : 'Not rated yet'}
          </div>
        </div>

        <div className="ds-card p-5">
          <div className="flex items-center justify-between text-xs text-ink-muted">
            <span>Contests Participated</span>
            <Trophy className="h-4 w-4 text-amber-400" />
          </div>
          <div className="mt-2.5 text-2xl font-semibold tracking-tight text-ink">
            {summary?.totalContests || 0}
          </div>
          <div className="mt-1 text-[11px] text-ink-muted">across live APIs</div>
        </div>
      </div>

      {/* Live API Platform Cards */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        {/* Codeforces */}
        <div className="ds-card space-y-4 p-6">
          <div className="flex items-start justify-between gap-2">
            <div>
              <div className="flex items-center gap-2">
                <h2 className="text-base font-semibold text-ink">Codeforces</h2>
                <StatusBadge variant="accent">Official REST API</StatusBadge>
                <StatusBadge variant={statusVariant(cf?.connectionStatus)} dot>
                  {cf?.connectionStatus === 'CONNECTED' ? 'Synced' : cf?.connectionStatus === 'PARTIAL_DATA' ? 'Partial' : cf?.connectionStatus === 'SYNC_FAILED' ? 'Failed' : 'Not Connected'}
                </StatusBadge>
              </div>
              <p className="mt-1 text-xs text-ink-muted">
                Retrieves current/max rating, rank, contest history, unique solved problems, and topic tags.
              </p>
            </div>
            {cf?.profileUrl && (
              <a href={cf.profileUrl} target="_blank" rel="noreferrer" className="text-ink-muted hover:text-ink">
                <ExternalLink className="h-4 w-4" />
              </a>
            )}
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              handleConnectLive('CODEFORCES', cfHandle);
            }}
            className="flex gap-2"
          >
            <input
              className="ds-input font-mono text-sm"
              placeholder="e.g. tourist or your_handle"
              value={cfHandle}
              onChange={(e) => setCfHandle(e.target.value)}
              required
            />
            <button type="submit" disabled={busyPlatform === 'CODEFORCES'} className="ds-btn-primary shrink-0 py-2 text-xs">
              {busyPlatform === 'CODEFORCES' && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
              {cf?.handle ? 'Sync' : 'Connect'}
            </button>
          </form>

          {cf?.lastError && (
            <div className="rounded-lg border border-rose-500/30 bg-rose-500/10 px-3 py-2 text-xs text-rose-500">
              {cf.lastError}
            </div>
          )}

          {cf?.totalSolved != null && (
            <div className="grid grid-cols-3 gap-3 rounded-lg border border-line bg-canvas/50 p-3.5 text-center">
              <div>
                <div className="text-[10px] uppercase text-ink-muted">Rating / Max</div>
                <div className="mt-1 font-mono text-sm font-semibold text-ink">
                  {cf.currentRating ?? '—'} / {cf.maxRating ?? '—'}
                </div>
                <div className="text-[10px] capitalize text-accent">{cf.rankLabel || 'Unrated'}</div>
              </div>
              <div>
                <div className="text-[10px] uppercase text-ink-muted">Solved*</div>
                <div className="mt-1 font-mono text-sm font-semibold text-ink">{cf.totalSolved}</div>
                <div className="text-[10px] text-ink-muted">unique OK</div>
              </div>
              <div>
                <div className="text-[10px] uppercase text-ink-muted">Contests</div>
                <div className="mt-1 font-mono text-sm font-semibold text-ink">{cf.contestsParticipated ?? 0}</div>
                <div className="text-[10px] text-ink-muted">{formatRelativeTime(cf.lastSyncedAt)}</div>
              </div>
            </div>
          )}

          {cf?.handle && cf.connectionStatus !== 'NOT_CONNECTED' && (
            <div className="flex items-center justify-end gap-2">
              <button onClick={() => handleResync('CODEFORCES')} disabled={busyPlatform === 'CODEFORCES'} className="ds-btn-secondary py-1.5 text-xs">
                <RefreshCw className="h-3 w-3" /> Refresh
              </button>
              <button onClick={() => handleDisconnect('CODEFORCES')} className="ds-btn-secondary py-1.5 text-xs text-rose-500 hover:bg-rose-500/10">
                <Unplug className="h-3 w-3" /> Disconnect
              </button>
            </div>
          )}
        </div>

        {/* LeetCode */}
        <div className="ds-card space-y-4 p-6">
          <div className="flex items-start justify-between gap-2">
            <div>
              <div className="flex items-center gap-2">
                <h2 className="text-base font-semibold text-ink">LeetCode</h2>
                <StatusBadge variant="neutral">Public GraphQL</StatusBadge>
                <StatusBadge variant={statusVariant(lc?.connectionStatus)} dot>
                  {lc?.connectionStatus === 'CONNECTED' ? 'Synced' : lc?.connectionStatus === 'PARTIAL_DATA' ? 'Partial' : lc?.connectionStatus === 'SYNC_FAILED' ? 'Failed' : 'Not Connected'}
                </StatusBadge>
              </div>
              <p className="mt-1 text-xs text-ink-muted">
                Retrieves total/easy/medium/hard solved counts, contest rating, global ranking, and topic stats.
              </p>
            </div>
            {lc?.profileUrl && (
              <a href={lc.profileUrl} target="_blank" rel="noreferrer" className="text-ink-muted hover:text-ink">
                <ExternalLink className="h-4 w-4" />
              </a>
            )}
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              handleConnectLive('LEETCODE', lcHandle);
            }}
            className="flex gap-2"
          >
            <input
              className="ds-input font-mono text-sm"
              placeholder="e.g. lee215 or your_username"
              value={lcHandle}
              onChange={(e) => setLcHandle(e.target.value)}
              required
            />
            <button type="submit" disabled={busyPlatform === 'LEETCODE'} className="ds-btn-primary shrink-0 py-2 text-xs">
              {busyPlatform === 'LEETCODE' && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
              {lc?.handle ? 'Sync' : 'Connect'}
            </button>
          </form>

          {lc?.lastError && (
            <div className="rounded-lg border border-rose-500/30 bg-rose-500/10 px-3 py-2 text-xs text-rose-500">
              {lc.lastError}
            </div>
          )}

          {lc?.totalSolved != null && (
            <div className="grid grid-cols-3 gap-3 rounded-lg border border-line bg-canvas/50 p-3.5 text-center">
              <div>
                <div className="text-[10px] uppercase text-ink-muted">Total Solved</div>
                <div className="mt-1 font-mono text-sm font-semibold text-ink">{lc.totalSolved}</div>
                <div className="text-[10px] text-ink-muted">
                  E:{lc.easySolved ?? 0} M:{lc.mediumSolved ?? 0} H:{lc.hardSolved ?? 0}
                </div>
              </div>
              <div>
                <div className="text-[10px] uppercase text-ink-muted">Contest Rating</div>
                <div className="mt-1 font-mono text-sm font-semibold text-ink">{lc.currentRating ?? '—'}</div>
                <div className="text-[10px] text-ink-muted">{lc.contestsParticipated ?? 0} contests</div>
              </div>
              <div>
                <div className="text-[10px] uppercase text-ink-muted">Global Rank</div>
                <div className="mt-1 font-mono text-sm font-semibold text-ink">
                  {lc.globalRanking ? `#${lc.globalRanking.toLocaleString()}` : '—'}
                </div>
                <div className="text-[10px] text-ink-muted">{formatRelativeTime(lc.lastSyncedAt)}</div>
              </div>
            </div>
          )}

          {lc?.handle && lc.connectionStatus !== 'NOT_CONNECTED' && (
            <div className="flex items-center justify-end gap-2">
              <button onClick={() => handleResync('LEETCODE')} disabled={busyPlatform === 'LEETCODE'} className="ds-btn-secondary py-1.5 text-xs">
                <RefreshCw className="h-3 w-3" /> Refresh
              </button>
              <button onClick={() => handleDisconnect('LEETCODE')} className="ds-btn-secondary py-1.5 text-xs text-rose-500 hover:bg-rose-500/10">
                <Unplug className="h-3 w-3" /> Disconnect
              </button>
            </div>
          )}
        </div>
      </div>

      {/* Charts Row */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        {/* Codeforces Rating Progression */}
        <div className="ds-card p-6 lg:col-span-2">
          <h2 className="text-sm font-semibold text-ink">Codeforces Rating Progression</h2>
          <p className="mt-0.5 text-xs text-ink-muted">Historical contest rating from official Codeforces API</p>
          {cfHistory.length === 0 ? (
            <div className="flex h-56 items-center justify-center rounded-lg border border-dashed border-line-strong bg-canvas/40 text-xs text-ink-muted">
              Connect a rated Codeforces handle to plot rating progression.
            </div>
          ) : (
            <div className="mt-4 h-60 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <LineChart data={cfHistory} margin={{ top: 8, right: 12, left: -16, bottom: 8 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="var(--border-line)" vertical={false} />
                  <XAxis dataKey="date" tickFormatter={(d) => d.slice(0, 7)} tick={{ fill: 'var(--text-muted)', fontSize: 10 }} tickLine={false} />
                  <YAxis domain={['dataMin - 100', 'dataMax + 100']} tick={{ fill: 'var(--text-muted)', fontSize: 11 }} axisLine={false} tickLine={false} />
                  <Tooltip
                    contentStyle={{
                      backgroundColor: 'var(--bg-surface)',
                      border: '1px solid var(--border-strong)',
                      borderRadius: '0.5rem',
                      fontSize: '12px',
                    }}
                  />
                  <Line type="monotone" dataKey="rating" stroke="#6366f1" strokeWidth={2} dot={false} />
                </LineChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>

        {/* Difficulty breakdown */}
        <div className="ds-card p-6">
          <h2 className="text-sm font-semibold text-ink">Problem Difficulty</h2>
          <p className="mt-0.5 text-xs text-ink-muted">LeetCode Easy / Medium / Hard</p>
          {!hasDifficulty ? (
            <div className="flex h-56 items-center justify-center rounded-lg border border-dashed border-line-strong bg-canvas/40 text-center text-xs text-ink-muted">
              Connect LeetCode to view difficulty breakdown.
            </div>
          ) : (
            <div className="mt-4 h-60 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={difficultyData} margin={{ top: 8, right: 8, left: -20, bottom: 8 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="var(--border-line)" vertical={false} />
                  <XAxis dataKey="name" tick={{ fill: 'var(--text-muted)', fontSize: 12 }} tickLine={false} />
                  <YAxis allowDecimals={false} tick={{ fill: 'var(--text-muted)', fontSize: 11 }} axisLine={false} tickLine={false} />
                  <Tooltip
                    contentStyle={{
                      backgroundColor: 'var(--bg-surface)',
                      border: '1px solid var(--border-strong)',
                      borderRadius: '0.5rem',
                      fontSize: '12px',
                    }}
                  />
                  <Bar dataKey="count" radius={[6, 6, 0, 0]} maxBarSize={50}>
                    {difficultyData.map((d) => (
                      <Cell key={d.name} fill={DIFF_COLORS[d.name]} />
                    ))}
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>
      </div>

      {/* Topic-wise breakdown */}
      {topicData.length > 0 && (
        <div className="ds-card p-6">
          <h2 className="text-sm font-semibold text-ink">Top Problem Topics (Merged Live Data)</h2>
          <p className="mt-0.5 text-xs text-ink-muted">Combined topic tags returned by LeetCode & Codeforces</p>
          <div className="mt-4 h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={topicData} margin={{ top: 8, right: 12, left: -16, bottom: 32 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="var(--border-line)" vertical={false} />
                <XAxis
                  dataKey="topic"
                  tick={{ fill: 'var(--text-muted)', fontSize: 10 }}
                  interval={0}
                  angle={-25}
                  textAnchor="end"
                  tickLine={false}
                />
                <YAxis allowDecimals={false} tick={{ fill: 'var(--text-muted)', fontSize: 11 }} axisLine={false} tickLine={false} />
                <Tooltip
                  contentStyle={{
                    backgroundColor: 'var(--bg-surface)',
                    border: '1px solid var(--border-strong)',
                    borderRadius: '0.5rem',
                    fontSize: '12px',
                  }}
                />
                <Bar dataKey="count" name="Solved" fill="#06b6d4" radius={[6, 6, 0, 0]} maxBarSize={42} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      )}

      {/* GeeksforGeeks & HackerRank — Link/Username Auto-Fetch + Optional Manual Override */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        {[
          {
            key: 'GEEKSFORGEEKS',
            label: 'GeeksforGeeks',
            badge: 'Public Profile',
            placeholder: 'https://geeksforgeeks.org/user/... or handle',
            desc: 'Paste your GFG profile URL or username to automatically fetch solved count, coding score, rank, and streaks.',
            inputVal: gfgInput,
            setInputVal: setGfgInput,
            scoreLabel: 'Coding Score',
          },
          {
            key: 'HACKERRANK',
            label: 'HackerRank',
            badge: 'Public JSON API',
            placeholder: 'https://hackerrank.com/profile/... or handle',
            desc: 'Paste your HackerRank profile URL or username to automatically fetch badges, stars, practice points, and medals.',
            inputVal: hrInput,
            setInputVal: setHrInput,
            scoreLabel: 'Practice Score',
          },
        ].map((cfg) => {
          const p = getPlatform(cfg.key);
          const form = manualForms[cfg.key];
          const entries = p?.topicBreakdown ? Object.entries(p.topicBreakdown) : [];
          const hasData = p && (p.totalSolved != null || p.currentRating != null || p.rankLabel);

          return (
            <div key={cfg.key} className="ds-card space-y-4 p-6">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <div className="flex flex-wrap items-center gap-2">
                    <h2 className="text-base font-semibold text-ink">{cfg.label}</h2>
                    <StatusBadge variant={p?.dataAvailability === 'SELF_REPORTED' ? 'warning' : 'accent'}>
                      {p?.dataAvailability === 'SELF_REPORTED' ? 'Manual Override' : cfg.badge}
                    </StatusBadge>
                    <StatusBadge variant={statusVariant(p?.connectionStatus)} dot>
                      {p?.connectionStatus === 'CONNECTED'
                        ? 'Synced'
                        : p?.connectionStatus === 'PARTIAL_DATA'
                        ? 'Partial'
                        : p?.connectionStatus === 'SYNC_FAILED'
                        ? 'Failed'
                        : 'Not Connected'}
                    </StatusBadge>
                  </div>
                  <p className="mt-1 text-xs text-ink-muted">{cfg.desc}</p>
                </div>
                {p?.profileUrl && (
                  <a href={p.profileUrl} target="_blank" rel="noreferrer" className="text-ink-muted hover:text-ink" title={`Open ${cfg.label} profile`}>
                    <ExternalLink className="h-4 w-4" />
                  </a>
                )}
              </div>

              {/* Primary Link / Handle Sync Form */}
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  handleConnectLive(cfg.key, cfg.inputVal);
                }}
                className="flex gap-2"
              >
                <input
                  className="ds-input font-mono text-xs"
                  placeholder={cfg.placeholder}
                  value={cfg.inputVal}
                  onChange={(e) => cfg.setInputVal(e.target.value)}
                  required
                />
                <button type="submit" disabled={busyPlatform === cfg.key} className="ds-btn-primary shrink-0 py-2 text-xs">
                  {busyPlatform === cfg.key && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                  {p?.handle ? 'Sync' : 'Connect'}
                </button>
              </form>

              {p?.lastError && (
                <div className="rounded-lg border border-rose-500/30 bg-rose-500/10 px-3 py-2 text-xs text-rose-500">
                  {p.lastError}
                </div>
              )}

              {/* Analytics Summary Card */}
              {hasData && (
                <div className="space-y-3 rounded-lg border border-line bg-canvas/50 p-3.5">
                  <div className="grid grid-cols-3 gap-3 text-center">
                    <div>
                      <div className="text-[10px] uppercase text-ink-muted">Solved</div>
                      <div className="mt-1 font-mono text-sm font-semibold text-ink">{p.totalSolved ?? 0}</div>
                      <div className="text-[10px] text-ink-muted">
                        {p.dataAvailability === 'SELF_REPORTED' ? 'manual' : 'fetched'}
                      </div>
                    </div>
                    <div>
                      <div className="text-[10px] uppercase text-ink-muted">{cfg.scoreLabel}</div>
                      <div className="mt-1 font-mono text-sm font-semibold text-ink">{p.currentRating ?? '—'}</div>
                      <div className="text-[10px] text-ink-muted">points</div>
                    </div>
                    <div>
                      <div className="text-[10px] uppercase text-ink-muted">Rank / Badges</div>
                      <div className="mt-1 truncate text-xs font-semibold text-accent">{p.rankLabel || '—'}</div>
                      <div className="text-[10px] text-ink-muted">{formatRelativeTime(p.lastSyncedAt)}</div>
                    </div>
                  </div>

                  {entries.length > 0 && (
                    <div className="flex flex-wrap gap-1.5 border-t border-line pt-2.5">
                      {entries.slice(0, 8).map(([k, v]) => (
                        <span key={k} className="rounded-md border border-line bg-surface px-2 py-0.5 text-[10px] text-ink-secondary">
                          {k}: <strong className="font-mono text-ink">{v}</strong>
                        </span>
                      ))}
                    </div>
                  )}
                </div>
              )}

              {/* Controls + optional manual override toggle */}
              <div className="flex flex-wrap items-center justify-between gap-2">
                <button
                  type="button"
                  onClick={() => setOpenManual((prev) => ({ ...prev, [cfg.key]: !prev[cfg.key] }))}
                  className="text-[11px] font-medium text-ink-muted transition hover:text-accent"
                >
                  {openManual[cfg.key] ? 'Hide manual override ▲' : 'Manual override (optional) ▼'}
                </button>
                {p?.handle && p.connectionStatus !== 'NOT_CONNECTED' && (
                  <div className="flex items-center gap-2">
                    <button onClick={() => handleResync(cfg.key)} disabled={busyPlatform === cfg.key} className="ds-btn-secondary py-1.5 text-xs">
                      <RefreshCw className="h-3 w-3" /> Refresh
                    </button>
                    <button onClick={() => handleDisconnect(cfg.key)} className="ds-btn-secondary py-1.5 text-xs text-rose-500 hover:bg-rose-500/10">
                      <Unplug className="h-3 w-3" /> Disconnect
                    </button>
                  </div>
                )}
              </div>

              {openManual[cfg.key] && (
                <form
                  onSubmit={(e) => handleSaveManual(cfg.key, e)}
                  className="space-y-3 rounded-lg border border-dashed border-line-strong bg-canvas/40 p-3.5"
                >
                  <p className="text-[11px] text-ink-muted">
                    Use only if your profile is private or the site layout changes. Values are labeled <code className="font-mono">SELF_REPORTED</code>.
                  </p>
                  <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-3">
                    <div>
                      <label className="ds-label">Problems solved</label>
                      <input
                        type="number"
                        min="0"
                        className="ds-input py-1.5 text-xs"
                        value={form.problemsSolved}
                        onChange={(e) => updateManual(cfg.key, 'problemsSolved', e.target.value)}
                      />
                    </div>
                    <div>
                      <label className="ds-label">Score</label>
                      <input
                        type="number"
                        min="0"
                        className="ds-input py-1.5 text-xs"
                        value={form.codingScore}
                        onChange={(e) => updateManual(cfg.key, 'codingScore', e.target.value)}
                      />
                    </div>
                    <div>
                      <label className="ds-label">Badges / rank</label>
                      <input
                        className="ds-input py-1.5 text-xs"
                        value={form.badges}
                        onChange={(e) => updateManual(cfg.key, 'badges', e.target.value)}
                      />
                    </div>
                  </div>
                  <div className="flex justify-end">
                    <button type="submit" disabled={busyPlatform === cfg.key} className="ds-btn-secondary py-1.5 text-xs">
                      <Save className="h-3 w-3" /> Save override
                    </button>
                  </div>
                </form>
              )}
            </div>
          );
        })}
      </div>

      {/* Notices */}
      <div className="ds-card space-y-2 p-5">
        <div className="flex items-center gap-2 text-xs font-semibold text-ink">
          <Info className="h-4 w-4 text-accent" />
          Data Availability & Source Transparency
        </div>
        {(summary?.notices || []).map((n, idx) => (
          <p key={idx} className="text-xs leading-relaxed text-ink-secondary">• {n}</p>
        ))}
      </div>
    </div>
  );
}
