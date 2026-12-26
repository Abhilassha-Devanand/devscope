import { useCallback, useEffect, useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  AlertCircle,
  BookOpen,
  Code2,
  ExternalLink,
  GitBranch,
  GitFork,
  GitPullRequest,
  Info,
  Loader2,
  Lock,
  RefreshCw,
  Search,
  Sparkles,
  Star,
  Unplug,
  X,
} from 'lucide-react';
import {
  Area,
  AreaChart,
  CartesianGrid,
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import StatusBadge from '../components/common/StatusBadge';
import { githubService } from '../services/githubService';
import { useToast } from '../context/ToastContext';
import { extractApiError, formatRelativeTime } from '../utils/constants';

const CHART_COLORS = ['#6366f1', '#06b6d4', '#10b981', '#f59e0b', '#ec4899', '#8b5cf6', '#14b8a6', '#f97316'];

const DOC_BADGE = {
  STRONG: 'success',
  BASIC: 'accent',
  MINIMAL: 'warning',
  MISSING: 'neutral',
};

function CategoryPills({ label, items }) {
  if (!items || items.length === 0) return null;
  return (
    <div>
      <div className="mb-1.5 text-[11px] font-medium uppercase tracking-wider text-ink-muted">{label}</div>
      <div className="flex flex-wrap gap-1.5">
        {items.map((item) => (
          <span
            key={item}
            className="rounded-md border border-line bg-elevated px-2.5 py-1 text-xs font-medium text-ink-secondary"
          >
            {item}
          </span>
        ))}
      </div>
    </div>
  );
}

export default function GitHubAnalyticsPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [analytics, setAnalytics] = useState(null);
  const [loading, setLoading] = useState(true);
  const [syncing, setSyncing] = useState(false);
  const [connecting, setConnecting] = useState(false);
  const [usernameInput, setUsernameInput] = useState('');
  const [tokenInput, setTokenInput] = useState('');
  const [connectingToken, setConnectingToken] = useState(false);
  const [search, setSearch] = useState('');
  const [langFilter, setLangFilter] = useState('ALL');
  const [oauthNotice, setOauthNotice] = useState('');

  const [selectedRepo, setSelectedRepo] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);

  const toast = useToast();

  const loadAnalytics = useCallback(async () => {
    try {
      const data = await githubService.getAnalytics();
      setAnalytics(data);
      if (data.status?.username && !usernameInput) {
        setUsernameInput(data.status.username);
      }
    } catch (err) {
      toast.error(extractApiError(err, 'Could not load GitHub analytics.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadAnalytics();
    if (searchParams.get('connected') === 'true') {
      toast.success('GitHub OAuth account connected and synchronized!');
      setSearchParams({}, { replace: true });
    } else if (searchParams.get('error')) {
      toast.error('GitHub OAuth connection failed. Please try again or use a public username.');
      setSearchParams({}, { replace: true });
    }
  }, [loadAnalytics]);

  const handleConnectPublic = async (e) => {
    e.preventDefault();
    const cleaned = usernameInput.trim();
    if (!cleaned) return;
    setConnecting(true);
    setOauthNotice('');
    try {
      const data = await githubService.connectPublic(cleaned);
      setAnalytics(data);
      toast.success(`Synced ${data.totalRepositories} real repositories for @${data.status.username}.`);
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to connect GitHub username.'));
    } finally {
      setConnecting(false);
    }
  };

  const handleConnectToken = async (e) => {
    e.preventDefault();
    const cleaned = tokenInput.trim();
    if (!cleaned) return;
    setConnectingToken(true);
    setOauthNotice('');
    try {
      const data = await githubService.connectToken(cleaned);
      setAnalytics(data);
      setTokenInput('');
      toast.success(`Authenticated & synced ${data.totalRepositories} repositories for @${data.status.username}!`);
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to authenticate with GitHub token.'));
    } finally {
      setConnectingToken(false);
    }
  };

  const handleOAuthConnect = async () => {
    setOauthNotice('');
    try {
      const res = await githubService.getOAuthUrl();
      if (res.configured && res.authorizationUrl) {
        window.location.href = res.authorizationUrl;
      } else {
        setOauthNotice(res.message);
      }
    } catch (err) {
      toast.error(extractApiError(err, 'Could not start GitHub OAuth flow.'));
    }
  };

  const handleSync = async () => {
    setSyncing(true);
    try {
      const data = await githubService.sync();
      setAnalytics(data);
      toast.success(`Re-synced ${data.totalRepositories} repositories.`);
    } catch (err) {
      toast.error(extractApiError(err, 'GitHub sync failed.'));
    } finally {
      setSyncing(false);
    }
  };

  const handleDisconnect = async () => {
    try {
      await githubService.disconnect();
      toast.info('GitHub disconnected and synced data cleared.');
      await loadAnalytics();
      setSelectedRepo(null);
    } catch (err) {
      toast.error(extractApiError(err, 'Could not disconnect GitHub.'));
    }
  };

  const openRepoDetail = async (repoId) => {
    setDetailLoading(true);
    setSelectedRepo({ loading: true });
    try {
      const detail = await githubService.getRepositoryDetail(repoId);
      setSelectedRepo(detail);
    } catch (err) {
      setSelectedRepo(null);
      toast.error(extractApiError(err, 'Could not load repository intelligence.'));
    } finally {
      setDetailLoading(false);
    }
  };

  const availableLanguages = useMemo(() => {
    if (!analytics?.recentRepositories) return [];
    const set = new Set();
    analytics.recentRepositories.forEach((r) => {
      if (r.primaryLanguage) set.add(r.primaryLanguage);
    });
    return Array.from(set).sort();
  }, [analytics]);

  const filteredRepos = useMemo(() => {
    const list = analytics?.recentRepositories || [];
    return list.filter((r) => {
      if (langFilter !== 'ALL' && r.primaryLanguage !== langFilter) return false;
      if (search.trim()) {
        const q = search.toLowerCase();
        const matchName = r.name.toLowerCase().includes(q);
        const matchDesc = (r.description || '').toLowerCase().includes(q);
        const matchTech = (r.technologies || []).some((t) => t.toLowerCase().includes(q));
        if (!matchName && !matchDesc && !matchTech) return false;
      }
      return true;
    });
  }, [analytics, search, langFilter]);

  if (loading) {
    return (
      <div className="space-y-6">
        <div className="h-14 w-1/2 animate-pulse rounded-xl bg-surface" />
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {[1, 2, 3, 4].map((i) => (
            <div key={i} className="h-28 animate-pulse rounded-xl border border-line bg-surface" />
          ))}
        </div>
        <div className="h-72 animate-pulse rounded-xl border border-line bg-surface" />
      </div>
    );
  }

  const status = analytics?.status;
  const isConnected =
    status?.connectionStatus === 'CONNECTED' || status?.connectionStatus === 'PARTIAL_DATA';

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
          <div className="flex items-center gap-2.5">
            <h1 className="text-2xl font-semibold tracking-tight text-ink">GitHub Intelligence</h1>
            <StatusBadge
              variant={
                status?.connectionStatus === 'CONNECTED'
                  ? 'success'
                  : status?.connectionStatus === 'PARTIAL_DATA'
                  ? 'warning'
                  : status?.connectionStatus === 'SYNC_FAILED'
                  ? 'danger'
                  : 'neutral'
              }
              dot
            >
              {status?.connectionStatus === 'CONNECTED'
                ? `Connected (${status.authMode === 'OAUTH' ? 'OAuth' : status.authMode === 'TOKEN' ? 'Token' : 'Public'})`
                : status?.connectionStatus === 'PARTIAL_DATA'
                ? 'Partial Sync'
                : status?.connectionStatus === 'SYNC_FAILED'
                ? 'Sync Failed'
                : 'Not Connected'}
            </StatusBadge>
          </div>
          <p className="mt-1 text-sm text-ink-secondary">
            {isConnected && status?.username ? (
              <>
                Tracking{' '}
                <a
                  href={status.profileUrl || `https://github.com/${status.username}`}
                  target="_blank"
                  rel="noreferrer"
                  className="font-mono text-xs text-accent hover:underline"
                >
                  @{status.username}
                </a>
                <span className="mx-2 text-line-strong">·</span>
                Last synced: <span className="font-mono text-xs">{formatRelativeTime(status.lastSyncedAt)}</span>
              </>
            ) : (
              'Connect your GitHub account or enter any public GitHub username to analyze real repositories.'
            )}
          </p>
        </div>

        {isConnected && (
          <div className="flex items-center gap-2">
            <button onClick={handleSync} disabled={syncing} className="ds-btn-secondary py-2 text-xs">
              {syncing ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <RefreshCw className="h-3.5 w-3.5" />}
              {syncing ? 'Syncing…' : 'Sync now'}
            </button>
            <button
              onClick={handleDisconnect}
              className="ds-btn-secondary py-2 text-xs text-rose-500 hover:bg-rose-500/10"
              title="Disconnect GitHub"
            >
              <Unplug className="h-3.5 w-3.5" />
              Disconnect
            </button>
          </div>
        )}
      </div>

      {/* Connect Panel (shown prominently when disconnected, or collapsed change option) */}
      <div className="ds-card p-6">
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          <form onSubmit={handleConnectPublic} className="space-y-3">
            <div>
              <h2 className="text-sm font-semibold text-ink">
                {isConnected ? 'Switch or Re-connect Public Username' : 'Connect Public GitHub Profile'}
              </h2>
              <p className="mt-0.5 text-xs text-ink-muted">
                Pulls real live data directly from the GitHub REST API — repositories, languages, commits, PRs, READMEs, and tech stacks.
              </p>
            </div>
            <div className="flex flex-col gap-2.5 sm:flex-row">
              <input
                type="text"
                className="ds-input font-mono text-sm"
                placeholder="e.g. octocat or your-username"
                value={usernameInput}
                onChange={(e) => setUsernameInput(e.target.value)}
                required
              />
              <button type="submit" disabled={connecting} className="ds-btn-primary shrink-0">
                {connecting ? <Loader2 className="h-4 w-4 animate-spin" /> : <GitBranch className="h-4 w-4" />}
                {connecting ? 'Syncing GitHub…' : isConnected ? 'Update & Sync' : 'Connect & Sync'}
              </button>
            </div>
          </form>

          <div className="flex flex-col justify-between gap-3 rounded-xl border border-line bg-canvas/50 p-4">
            <div>
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <Lock className="h-4 w-4 text-accent" />
                  <h3 className="text-sm font-medium text-ink">Authenticated Access (5,000 req/hr & Deep Sync)</h3>
                </div>
                <a
                  href="https://github.com/settings/tokens/new?scopes=read:user,repo&description=DevScope"
                  target="_blank"
                  rel="noreferrer"
                  className="shrink-0 text-[11px] font-medium text-accent hover:underline"
                >
                  Create token ↗
                </a>
              </div>
              <p className="mt-1 text-xs text-ink-secondary">
                Paste a read-only GitHub Personal Access Token (stored encrypted with AES-256-GCM, never returned to browser) or use GitHub OAuth.
              </p>
            </div>
            <form onSubmit={handleConnectToken} className="flex flex-col gap-2 sm:flex-row">
              <input
                type="password"
                autoComplete="off"
                className="ds-input py-2 font-mono text-xs"
                placeholder="ghp_… or github_pat_…"
                value={tokenInput}
                onChange={(e) => setTokenInput(e.target.value)}
              />
              <button type="submit" disabled={connectingToken || !tokenInput.trim()} className="ds-btn-primary shrink-0 py-2 text-xs">
                {connectingToken ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <Lock className="h-3.5 w-3.5" />}
                Connect Token
              </button>
            </form>
            <div>
              <button onClick={handleOAuthConnect} className="ds-btn-secondary py-1.5 text-[11px]">
                <GitBranch className="h-3 w-3" />
                {status?.oauthConfigured ? 'Connect with GitHub OAuth' : 'GitHub OAuth (needs backend env keys)'}
              </button>
            </div>
          </div>
        </div>

        {oauthNotice && (
          <div className="mt-4 flex items-start gap-2.5 rounded-lg border border-amber-500/30 bg-amber-500/10 px-3.5 py-2.5 text-xs text-amber-600 dark:text-amber-400">
            <Info className="mt-0.5 h-4 w-4 shrink-0" />
            <span>{oauthNotice}</span>
          </div>
        )}

        {status?.lastError && (
          <div className="mt-4 flex items-start gap-2.5 rounded-lg border border-rose-500/30 bg-rose-500/10 px-3.5 py-2.5 text-xs text-rose-500">
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
            <span>{status.lastError}</span>
          </div>
        )}
      </div>

      {/* Analytics body when connected */}
      {isConnected && analytics && (
        <>
          {/* KPI Strip */}
          <div className="grid grid-cols-2 gap-4 lg:grid-cols-6">
            {[
              {
                label: 'Repositories',
                value: analytics.totalRepositories,
                sub: `${analytics.publicRepositories} pub · ${analytics.privateRepositories} priv`,
                icon: BookOpen,
              },
              { label: 'Total Stars', value: analytics.totalStars, sub: 'across repos', icon: Star },
              { label: 'Total Forks', value: analytics.totalForks, sub: 'across repos', icon: GitFork },
              {
                label: 'Commits (30d)',
                value: analytics.commitsLast30Days,
                sub: `${analytics.commitsLast7Days} last 7 days`,
                icon: Code2,
              },
              {
                label: 'Pull Requests',
                value: analytics.totalPullRequests,
                sub: `${analytics.mergedPullRequests} merged`,
                icon: GitPullRequest,
              },
              { label: 'Open Issues', value: analytics.openIssues, sub: 'reported on GitHub', icon: AlertCircle },
            ].map((k) => {
              const Icon = k.icon;
              return (
                <div key={k.label} className="ds-card p-4">
                  <div className="flex items-center justify-between text-[11px] text-ink-muted">
                    <span>{k.label}</span>
                    <Icon className="h-3.5 w-3.5 text-accent" />
                  </div>
                  <div className="mt-2 text-2xl font-semibold tracking-tight text-ink">{k.value}</div>
                  <div className="mt-0.5 truncate text-[11px] text-ink-muted">{k.sub}</div>
                </div>
              );
            })}
          </div>

          {/* Charts Row */}
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
            {/* Language distribution */}
            <div className="ds-card p-6">
              <h2 className="text-sm font-semibold text-ink">Language Distribution</h2>
              <p className="mt-0.5 text-xs text-ink-muted">Aggregated across synced repositories</p>
              {analytics.languageDistribution.length === 0 ? (
                <div className="flex h-52 items-center justify-center text-xs text-ink-muted">
                  No language metadata detected yet.
                </div>
              ) : (
                <>
                  <div className="mt-4 h-48 w-full">
                    <ResponsiveContainer width="100%" height="100%">
                      <PieChart>
                        <Pie
                          data={analytics.languageDistribution}
                          dataKey="percentage"
                          nameKey="language"
                          innerRadius={48}
                          outerRadius={76}
                          paddingAngle={2}
                        >
                          {analytics.languageDistribution.map((entry, idx) => (
                            <Cell key={entry.language} fill={CHART_COLORS[idx % CHART_COLORS.length]} />
                          ))}
                        </Pie>
                        <Tooltip
                          formatter={(val) => `${val}%`}
                          contentStyle={{
                            backgroundColor: 'var(--bg-surface)',
                            border: '1px solid var(--border-strong)',
                            borderRadius: '0.5rem',
                            fontSize: '12px',
                          }}
                        />
                      </PieChart>
                    </ResponsiveContainer>
                  </div>
                  <div className="mt-3 space-y-1.5">
                    {analytics.languageDistribution.slice(0, 6).map((l, idx) => (
                      <div key={l.language} className="flex items-center justify-between text-xs">
                        <span className="flex items-center gap-2 text-ink-secondary">
                          <span
                            className="h-2.5 w-2.5 rounded-full"
                            style={{ backgroundColor: CHART_COLORS[idx % CHART_COLORS.length] }}
                          />
                          {l.language}
                        </span>
                        <span className="font-mono text-[11px] text-ink">{l.percentage}%</span>
                      </div>
                    ))}
                  </div>
                </>
              )}
            </div>

            {/* Commit activity */}
            <div className="ds-card p-6 lg:col-span-2">
              <div className="mb-4 flex items-center justify-between">
                <div>
                  <h2 className="text-sm font-semibold text-ink">30-Day Commit Activity</h2>
                  <p className="mt-0.5 text-xs text-ink-muted">
                    Real commit timestamps from analyzed repositories (not a proficiency score)
                  </p>
                </div>
                <span className="font-mono text-xs text-ink-muted">
                  {analytics.totalCommitsSynced} commits inspected
                </span>
              </div>
              <div className="h-64 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <AreaChart data={analytics.commitActivity} margin={{ top: 8, right: 8, left: -20, bottom: 4 }}>
                    <defs>
                      <linearGradient id="commitGrad" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="5%" stopColor="#6366f1" stopOpacity={0.35} />
                        <stop offset="95%" stopColor="#6366f1" stopOpacity={0.02} />
                      </linearGradient>
                    </defs>
                    <CartesianGrid strokeDasharray="3 3" stroke="var(--border-line)" vertical={false} />
                    <XAxis
                      dataKey="date"
                      tickFormatter={(d) => d.slice(5)}
                      tick={{ fill: 'var(--text-muted)', fontSize: 10 }}
                      axisLine={{ stroke: 'var(--border-line)' }}
                      tickLine={false}
                      interval={4}
                    />
                    <YAxis
                      allowDecimals={false}
                      tick={{ fill: 'var(--text-muted)', fontSize: 11 }}
                      axisLine={false}
                      tickLine={false}
                    />
                    <Tooltip
                      contentStyle={{
                        backgroundColor: 'var(--bg-surface)',
                        border: '1px solid var(--border-strong)',
                        borderRadius: '0.5rem',
                        fontSize: '12px',
                      }}
                    />
                    <Area
                      type="monotone"
                      dataKey="commits"
                      stroke="#6366f1"
                      strokeWidth={2}
                      fillOpacity={1}
                      fill="url(#commitGrad)"
                    />
                  </AreaChart>
                </ResponsiveContainer>
              </div>
            </div>
          </div>

          {/* Detected technologies summary */}
          {analytics.technologySummary?.length > 0 && (
            <div className="ds-card p-5">
              <div className="mb-3 flex items-center gap-2">
                <Sparkles className="h-4 w-4 text-accent" />
                <h2 className="text-sm font-semibold text-ink">Detected Technologies Across Repositories</h2>
              </div>
              <div className="flex flex-wrap gap-2">
                {analytics.technologySummary.map((tech) => (
                  <span
                    key={tech}
                    className="rounded-lg border border-line bg-elevated px-2.5 py-1 text-xs font-medium text-ink"
                  >
                    {tech}
                  </span>
                ))}
              </div>
            </div>
          )}

          {/* Repository Management Table */}
          <div className="ds-card overflow-hidden">
            <div className="flex flex-col justify-between gap-3 border-b border-line p-5 sm:flex-row sm:items-center">
              <div>
                <h2 className="text-sm font-semibold text-ink">
                  Repositories ({filteredRepos.length})
                </h2>
                <p className="text-xs text-ink-muted">Click any repository to open its Project Intelligence report.</p>
              </div>
              <div className="flex flex-col gap-2 sm:flex-row">
                <div className="relative">
                  <Search className="pointer-events-none absolute left-3 top-2.5 h-3.5 w-3.5 text-ink-muted" />
                  <input
                    type="text"
                    className="ds-input py-2 pl-8 text-xs sm:w-56"
                    placeholder="Filter by name or tech…"
                    value={search}
                    onChange={(e) => setSearch(e.target.value)}
                  />
                </div>
                <select
                  className="ds-input py-2 text-xs sm:w-40"
                  value={langFilter}
                  onChange={(e) => setLangFilter(e.target.value)}
                >
                  <option value="ALL">All languages</option>
                  {availableLanguages.map((lang) => (
                    <option key={lang} value={lang}>
                      {lang}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            {filteredRepos.length === 0 ? (
              <div className="p-10 text-center text-xs text-ink-muted">
                No repositories match your current filter.
              </div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="border-b border-line bg-canvas/60 text-[11px] uppercase tracking-wider text-ink-muted">
                    <tr>
                      <th className="px-5 py-3 font-medium">Repository</th>
                      <th className="px-4 py-3 font-medium">Language & Stack</th>
                      <th className="px-4 py-3 font-medium">Docs</th>
                      <th className="px-4 py-3 font-medium">Stars / Forks</th>
                      <th className="px-4 py-3 font-medium">Commits*</th>
                      <th className="px-4 py-3 font-medium">Updated</th>
                      <th className="px-5 py-3 text-right font-medium">Link</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-line">
                    {filteredRepos.map((repo) => (
                      <tr
                        key={repo.id}
                        onClick={() => openRepoDetail(repo.id)}
                        className="cursor-pointer transition hover:bg-elevated/60"
                      >
                        <td className="px-5 py-3.5">
                          <div className="flex items-center gap-2">
                            <span className="font-medium text-ink">{repo.name}</span>
                            <StatusBadge variant={repo.isPrivate ? 'warning' : 'neutral'}>
                              {repo.isPrivate ? 'Private' : 'Public'}
                            </StatusBadge>
                            {repo.isFork && <span className="text-[10px] text-ink-muted">Fork</span>}
                          </div>
                          <p className="mt-0.5 max-w-md truncate text-[11px] text-ink-muted">
                            {repo.description || 'No description provided'}
                          </p>
                        </td>
                        <td className="px-4 py-3.5">
                          <div className="flex flex-wrap gap-1">
                            {repo.primaryLanguage && (
                              <span className="rounded bg-accent-soft px-2 py-0.5 font-mono text-[10px] font-medium text-accent">
                                {repo.primaryLanguage}
                              </span>
                            )}
                            {(repo.technologies || [])
                              .filter((t) => t !== repo.primaryLanguage)
                              .slice(0, 3)
                              .map((t) => (
                                <span key={t} className="rounded bg-elevated px-2 py-0.5 text-[10px] text-ink-secondary">
                                  {t}
                                </span>
                              ))}
                          </div>
                        </td>
                        <td className="px-4 py-3.5">
                          <StatusBadge variant={DOC_BADGE[repo.documentationQuality] || 'neutral'}>
                            {repo.documentationQuality}
                          </StatusBadge>
                        </td>
                        <td className="px-4 py-3.5 font-mono text-[11px] text-ink-secondary">
                          <span className="inline-flex items-center gap-1">
                            <Star className="h-3 w-3 text-amber-400" /> {repo.starsCount}
                          </span>
                          <span className="mx-1.5 text-line-strong">/</span>
                          <span className="inline-flex items-center gap-1">
                            <GitFork className="h-3 w-3" /> {repo.forksCount}
                          </span>
                        </td>
                        <td className="px-4 py-3.5 font-mono text-[11px] text-ink">
                          {repo.commitCount}
                        </td>
                        <td className="px-4 py-3.5 font-mono text-[11px] text-ink-muted">
                          {formatRelativeTime(repo.repoUpdatedAt)}
                        </td>
                        <td className="px-5 py-3.5 text-right" onClick={(e) => e.stopPropagation()}>
                          <a
                            href={repo.htmlUrl}
                            target="_blank"
                            rel="noreferrer"
                            className="inline-flex rounded-md p-1.5 text-ink-muted transition hover:bg-elevated hover:text-ink"
                            title="Open on GitHub"
                          >
                            <ExternalLink className="h-3.5 w-3.5" />
                          </a>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {/* Notices */}
          {analytics.notices?.length > 0 && (
            <div className="ds-card space-y-2 p-5">
              <div className="flex items-center gap-2 text-xs font-semibold text-ink">
                <Info className="h-4 w-4 text-accent" />
                Data Availability & Methodology Notes
              </div>
              {analytics.notices.map((n, i) => (
                <p key={i} className="text-xs leading-relaxed text-ink-secondary">
                  • {n}
                </p>
              ))}
            </div>
          )}
        </>
      )}

      {/* Project Intelligence Slide-Over Drawer */}
      {selectedRepo && (
        <div className="fixed inset-0 z-50 flex justify-end">
          <div className="fixed inset-0 bg-black/60 backdrop-blur-sm" onClick={() => setSelectedRepo(null)} />
          <div className="relative z-10 flex h-full w-full max-w-xl flex-col border-l border-line bg-surface shadow-2xl">
            <div className="flex items-center justify-between border-b border-line px-6 py-4">
              <div className="min-w-0">
                <div className="flex items-center gap-2">
                  <Sparkles className="h-4 w-4 text-accent" />
                  <h2 className="truncate text-base font-semibold text-ink">
                    {selectedRepo.loading ? 'Loading intelligence…' : selectedRepo.name}
                  </h2>
                </div>
                {!selectedRepo.loading && (
                  <p className="truncate font-mono text-[11px] text-ink-muted">{selectedRepo.fullName}</p>
                )}
              </div>
              <button
                onClick={() => setSelectedRepo(null)}
                className="rounded-lg p-1.5 text-ink-muted hover:bg-elevated hover:text-ink"
                aria-label="Close repository details"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <div className="flex-1 space-y-6 overflow-y-auto p-6">
              {detailLoading || selectedRepo.loading ? (
                <div className="flex items-center justify-center py-20 text-sm text-ink-secondary">
                  <Loader2 className="mr-2 h-4 w-4 animate-spin text-accent" />
                  Loading Project Intelligence…
                </div>
              ) : (
                <>
                  <div className="flex flex-wrap items-center gap-2">
                    <StatusBadge variant={selectedRepo.isPrivate ? 'warning' : 'neutral'}>
                      {selectedRepo.isPrivate ? 'Private' : 'Public'}
                    </StatusBadge>
                    <StatusBadge variant={DOC_BADGE[selectedRepo.projectIntelligence?.documentationQuality] || 'neutral'}>
                      Docs: {selectedRepo.projectIntelligence?.documentationQuality || 'MISSING'}
                    </StatusBadge>
                    <span className="font-mono text-xs text-ink-muted">
                      branch: {selectedRepo.defaultBranch}
                    </span>
                    <a
                      href={selectedRepo.htmlUrl}
                      target="_blank"
                      rel="noreferrer"
                      className="ml-auto inline-flex items-center gap-1 text-xs font-medium text-accent hover:underline"
                    >
                      View on GitHub <ExternalLink className="h-3 w-3" />
                    </a>
                  </div>

                  {selectedRepo.description && (
                    <p className="text-sm leading-relaxed text-ink-secondary">{selectedRepo.description}</p>
                  )}

                  {/* Project Intelligence Insights */}
                  <div className="rounded-xl border border-accent/25 bg-accent-soft/50 p-4">
                    <h3 className="mb-2 text-xs font-semibold uppercase tracking-wider text-accent">
                      Project Intelligence Insights
                    </h3>
                    <ul className="space-y-1.5 text-xs leading-relaxed text-ink">
                      {(selectedRepo.projectIntelligence?.insights || []).map((ins, i) => (
                        <li key={i}>• {ins}</li>
                      ))}
                    </ul>
                  </div>

                  {/* Stack Categories */}
                  <div className="space-y-4">
                    <CategoryPills label="Languages" items={selectedRepo.projectIntelligence?.languages} />
                    <CategoryPills label="Frameworks" items={selectedRepo.projectIntelligence?.frameworks} />
                    <CategoryPills label="Frontend" items={selectedRepo.projectIntelligence?.frontend} />
                    <CategoryPills label="Backend" items={selectedRepo.projectIntelligence?.backend} />
                    <CategoryPills label="Databases" items={selectedRepo.projectIntelligence?.databases} />
                    <CategoryPills label="Testing" items={selectedRepo.projectIntelligence?.testing} />
                    <CategoryPills label="Cloud & DevOps" items={selectedRepo.projectIntelligence?.deployment} />
                    <CategoryPills label="Architecture Patterns" items={selectedRepo.projectIntelligence?.architecturePatterns} />
                  </div>

                  {/* Language byte breakdown */}
                  {selectedRepo.languages?.length > 0 && (
                    <div>
                      <h3 className="mb-2 text-xs font-semibold uppercase tracking-wider text-ink-muted">
                        Language Breakdown
                      </h3>
                      <div className="space-y-2">
                        {selectedRepo.languages.map((l) => (
                          <div key={l.language}>
                            <div className="mb-1 flex justify-between text-xs">
                              <span className="text-ink-secondary">{l.language}</span>
                              <span className="font-mono text-[11px] text-ink">
                                {l.percentage}% ({(l.bytes / 1024).toFixed(1)} KB)
                              </span>
                            </div>
                            <div className="h-1.5 w-full overflow-hidden rounded-full bg-elevated">
                              <div className="h-full rounded-full bg-accent" style={{ width: `${l.percentage}%` }} />
                            </div>
                          </div>
                        ))}
                      </div>
                    </div>
                  )}

                  {/* Pull Requests */}
                  {selectedRepo.pullRequests?.length > 0 && (
                    <div>
                      <h3 className="mb-2 text-xs font-semibold uppercase tracking-wider text-ink-muted">
                        Recent Pull Requests ({selectedRepo.pullRequests.length})
                      </h3>
                      <div className="space-y-2">
                        {selectedRepo.pullRequests.slice(0, 8).map((pr) => (
                          <a
                            key={pr.number}
                            href={pr.htmlUrl}
                            target="_blank"
                            rel="noreferrer"
                            className="flex items-center justify-between gap-2 rounded-lg border border-line bg-canvas/50 px-3 py-2 text-xs transition hover:border-line-strong"
                          >
                            <span className="truncate text-ink">
                              <span className="mr-1.5 font-mono text-ink-muted">#{pr.number}</span>
                              {pr.title}
                            </span>
                            <StatusBadge variant={pr.state === 'merged' ? 'accent' : pr.state === 'open' ? 'success' : 'neutral'}>
                              {pr.state}
                            </StatusBadge>
                          </a>
                        ))}
                      </div>
                    </div>
                  )}

                  {/* README Excerpt */}
                  {selectedRepo.readmeExcerpt && (
                    <div>
                      <h3 className="mb-2 text-xs font-semibold uppercase tracking-wider text-ink-muted">
                        README Excerpt
                      </h3>
                      <pre className="max-h-60 overflow-auto whitespace-pre-wrap rounded-lg border border-line bg-canvas p-3 font-mono text-[11px] leading-relaxed text-ink-secondary">
                        {selectedRepo.readmeExcerpt}
                      </pre>
                    </div>
                  )}
                </>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
