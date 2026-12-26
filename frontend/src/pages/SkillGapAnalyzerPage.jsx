import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  Info,
  Loader2,
  Play,
  ShieldAlert,
  Sparkles,
} from 'lucide-react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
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
import { skillService } from '../services/skillService';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import {
  SKILL_CATEGORY_LABELS,
  TARGET_ROLES,
  extractApiError,
  formatCategoryLabel,
  formatRelativeTime,
} from '../utils/constants';

const STATUS_META = {
  DEMONSTRATED: { label: 'Demonstrated', variant: 'success', color: '#10b981' },
  PARTIALLY_DEMONSTRATED: { label: 'Partially Demonstrated', variant: 'accent', color: '#6366f1' },
  SELF_REPORTED: { label: 'Self-Reported', variant: 'warning', color: '#f59e0b' },
  INSUFFICIENT_EVIDENCE: { label: 'Insufficient Evidence', variant: 'neutral', color: '#71717a' },
};

export default function SkillGapAnalyzerPage() {
  const { user } = useAuth();
  const [targetRole, setTargetRole] = useState(user?.targetRole || 'Software Engineer');
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(true);
  const [running, setRunning] = useState(false);
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [categoryFilter, setCategoryFilter] = useState('ALL');
  const [expandedId, setExpandedId] = useState(null);
  const toast = useToast();

  const loadReport = useCallback(async (role) => {
    setLoading(true);
    try {
      const data = await skillService.getAssessment(role);
      setReport(data);
    } catch (err) {
      toast.error(extractApiError(err, 'Could not load skill assessment.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadReport(targetRole);
  }, [targetRole, loadReport]);

  const handleRunAssessment = async () => {
    setRunning(true);
    try {
      const data = await skillService.runAssessment(targetRole);
      setReport(data);
      toast.success(`Assessment complete for ${targetRole}!`);
    } catch (err) {
      toast.error(extractApiError(err, 'Skill assessment failed.'));
    } finally {
      setRunning(false);
    }
  };

  const radarData = useMemo(() => {
    return (report?.categoryScores || []).map((c) => ({
      category: formatCategoryLabel(c.category)
        .replace(' Development', '')
        .replace(' Management', '')
        .replace('Data Structures & Algorithms', 'DSA')
        .replace('Programming Languages', 'Languages'),
      score: c.averageScore,
    }));
  }, [report]);

  const statusChartData = useMemo(() => {
    if (!report) return [];
    return [
      { key: 'DEMONSTRATED', name: 'Demonstrated', count: report.demonstratedCount },
      { key: 'PARTIALLY_DEMONSTRATED', name: 'Partial', count: report.partiallyDemonstratedCount },
      { key: 'SELF_REPORTED', name: 'Self-Reported', count: report.selfReportedCount },
      { key: 'INSUFFICIENT_EVIDENCE', name: 'Insufficient', count: report.insufficientEvidenceCount },
    ];
  }, [report]);

  const filteredItems = useMemo(() => {
    return (report?.assessments || []).filter((item) => {
      if (statusFilter !== 'ALL' && item.evidenceStatus !== statusFilter) return false;
      if (categoryFilter !== 'ALL' && item.category !== categoryFilter) return false;
      return true;
    });
  }, [report, statusFilter, categoryFilter]);

  const hasAssessments = (report?.assessments?.length || 0) > 0;

  return (
    <div className="space-y-6">
      {/* Header & Role Picker */}
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-ink">AI Skill Gap Analyzer</h1>
          <p className="mt-1 text-sm text-ink-secondary">
            Evidence-based scoring across 9 engineering categories — never confuses missing evidence with lack of knowledge.
          </p>
        </div>
        <div className="flex flex-col gap-2 sm:flex-row sm:items-center">
          <select
            className="ds-input py-2 text-xs sm:w-52"
            value={targetRole}
            onChange={(e) => setTargetRole(e.target.value)}
          >
            {TARGET_ROLES.map((r) => (
              <option key={r} value={r}>{r}</option>
            ))}
          </select>
          <button onClick={handleRunAssessment} disabled={running} className="ds-btn-primary shrink-0 py-2 text-xs">
            {running ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <Play className="h-3.5 w-3.5" />}
            {running ? 'Analyzing…' : 'Run Skill Assessment'}
          </button>
        </div>
      </div>

      {loading ? (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-5">
          {[1, 2, 3, 4, 5].map((i) => (
            <div key={i} className="h-24 animate-pulse rounded-xl border border-line bg-surface" />
          ))}
        </div>
      ) : !hasAssessments ? (
        <div className="ds-card flex flex-col items-center justify-center px-6 py-16 text-center">
          <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-accent-soft text-accent">
            <Sparkles className="h-6 w-6" />
          </div>
          <h2 className="mt-4 text-lg font-semibold text-ink">Ready to analyze {targetRole} readiness</h2>
          <p className="mt-1.5 max-w-lg text-sm text-ink-secondary">
            DevScope sends only sanitized repository metadata, coding topic counts, and declared skills to the Python FastAPI AI service — never passwords, emails, or OAuth tokens.
          </p>
          <button onClick={handleRunAssessment} disabled={running} className="ds-btn-primary mt-6">
            {running ? <Loader2 className="h-4 w-4 animate-spin" /> : <Play className="h-4 w-4" />}
            Run Skill Assessment
          </button>
        </div>
      ) : (
        <>
          {/* Summary Banner */}
          <div className="ds-card flex flex-col justify-between gap-3 p-5 sm:flex-row sm:items-center">
            <div className="text-sm text-ink-secondary">
              <strong className="text-ink">Summary:</strong> {report.summary}
            </div>
            <div className="flex shrink-0 items-center gap-2">
              <StatusBadge variant="accent">{report.providerUsed}</StatusBadge>
              {report.assessedAt && (
                <span className="font-mono text-[11px] text-ink-muted">
                  {formatRelativeTime(report.assessedAt)}
                </span>
              )}
            </div>
          </div>

          {/* KPI Strip */}
          <div className="grid grid-cols-2 gap-4 lg:grid-cols-5">
            <div className="ds-card p-4">
              <div className="text-[11px] text-ink-muted">Role Readiness</div>
              <div className="mt-1.5 text-2xl font-semibold text-ink">{report.overallReadinessScore}%</div>
              <div className="mt-2 h-1.5 w-full overflow-hidden rounded-full bg-elevated">
                <div className="h-full rounded-full bg-accent" style={{ width: `${report.overallReadinessScore}%` }} />
              </div>
            </div>
            <div className="ds-card p-4">
              <div className="text-[11px] text-emerald-500">Demonstrated</div>
              <div className="mt-1.5 text-2xl font-semibold text-ink">{report.demonstratedCount}</div>
              <div className="text-[10px] text-ink-muted">direct evidence</div>
            </div>
            <div className="ds-card p-4">
              <div className="text-[11px] text-accent">Partially Demonstrated</div>
              <div className="mt-1.5 text-2xl font-semibold text-ink">{report.partiallyDemonstratedCount}</div>
              <div className="text-[10px] text-ink-muted">limited depth</div>
            </div>
            <div className="ds-card p-4">
              <div className="text-[11px] text-amber-500">Self-Reported</div>
              <div className="mt-1.5 text-2xl font-semibold text-ink">{report.selfReportedCount}</div>
              <div className="text-[10px] text-ink-muted">awaiting artifact</div>
            </div>
            <div className="ds-card p-4">
              <div className="text-[11px] text-ink-muted">Insufficient Evidence</div>
              <div className="mt-1.5 text-2xl font-semibold text-ink">{report.insufficientEvidenceCount}</div>
              <div className="text-[10px] text-ink-muted">not assumed weak</div>
            </div>
          </div>

          {/* Charts */}
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
            <div className="ds-card p-6">
              <h2 className="text-sm font-semibold text-ink">Category Evidence Profile</h2>
              <p className="mt-0.5 text-xs text-ink-muted">Average evidenced score by engineering category</p>
              <div className="mt-4 h-64 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <RadarChart data={radarData}>
                    <PolarGrid stroke="var(--border-line)" />
                    <PolarAngleAxis dataKey="category" tick={{ fill: 'var(--text-secondary)', fontSize: 11 }} />
                    <Radar name="Score" dataKey="score" stroke="#6366f1" fill="#6366f1" fillOpacity={0.35} />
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
              <h2 className="text-sm font-semibold text-ink">Evidence Status Breakdown</h2>
              <p className="mt-0.5 text-xs text-ink-muted">Clear separation of verified vs uncorroborated skills</p>
              <div className="mt-4 h-64 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={statusChartData} margin={{ top: 10, right: 12, left: -16, bottom: 8 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="var(--border-line)" vertical={false} />
                    <XAxis dataKey="name" tick={{ fill: 'var(--text-muted)', fontSize: 11 }} tickLine={false} />
                    <YAxis allowDecimals={false} tick={{ fill: 'var(--text-muted)', fontSize: 11 }} axisLine={false} tickLine={false} />
                    <Tooltip
                      contentStyle={{
                        backgroundColor: 'var(--bg-surface)',
                        border: '1px solid var(--border-strong)',
                        borderRadius: '0.5rem',
                        fontSize: '12px',
                      }}
                    />
                    <Bar dataKey="count" radius={[6, 6, 0, 0]} maxBarSize={48}>
                      {statusChartData.map((s) => (
                        <Cell key={s.key} fill={STATUS_META[s.key]?.color || '#6366f1'} />
                      ))}
                    </Bar>
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>
          </div>

          {/* Filterable Skill Report */}
          <div className="ds-card overflow-hidden">
            <div className="flex flex-col justify-between gap-3 border-b border-line p-5 sm:flex-row sm:items-center">
              <div>
                <h2 className="text-sm font-semibold text-ink">
                  Detailed Skill Assessment ({filteredItems.length})
                </h2>
                <p className="text-xs text-ink-muted">Click any skill to inspect rationale, evidence sources, and recommendations.</p>
              </div>
              <div className="flex flex-col gap-2 sm:flex-row">
                <select className="ds-input py-2 text-xs sm:w-44" value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
                  <option value="ALL">All statuses</option>
                  <option value="DEMONSTRATED">Demonstrated</option>
                  <option value="PARTIALLY_DEMONSTRATED">Partially Demonstrated</option>
                  <option value="SELF_REPORTED">Self-Reported</option>
                  <option value="INSUFFICIENT_EVIDENCE">Insufficient Evidence</option>
                </select>
                <select className="ds-input py-2 text-xs sm:w-48" value={categoryFilter} onChange={(e) => setCategoryFilter(e.target.value)}>
                  <option value="ALL">All categories</option>
                  {Object.entries(SKILL_CATEGORY_LABELS).map(([k, v]) => (
                    <option key={k} value={k}>{v}</option>
                  ))}
                </select>
              </div>
            </div>

            <div className="divide-y divide-line">
              {filteredItems.map((item) => {
                const meta = STATUS_META[item.evidenceStatus] || STATUS_META.INSUFFICIENT_EVIDENCE;
                const open = expandedId === item.assessmentId;
                return (
                  <div key={item.assessmentId} className="transition hover:bg-elevated/40">
                    <button
                      type="button"
                      onClick={() => setExpandedId(open ? null : item.assessmentId)}
                      className="flex w-full items-center justify-between gap-4 px-5 py-3.5 text-left"
                    >
                      <div className="min-w-0 flex-1">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="text-sm font-medium text-ink">{item.skillName}</span>
                          <StatusBadge variant={meta.variant}>{meta.label}</StatusBadge>
                          <span className="rounded bg-elevated px-1.5 py-0.5 font-mono text-[10px] text-ink-muted">
                            {item.confidenceLevel} conf
                          </span>
                        </div>
                        <div className="mt-0.5 text-[11px] text-ink-muted">
                          {formatCategoryLabel(item.category)}
                          {item.evidence?.length > 0 && ` · ${item.evidence.length} evidence item(s)`}
                        </div>
                      </div>

                      <div className="flex items-center gap-4">
                        <div className="w-28 text-right">
                          {item.estimatedScore != null ? (
                            <>
                              <div className="font-mono text-xs font-semibold text-ink">
                                {Number(item.estimatedScore).toFixed(0)} / 100
                              </div>
                              <div className="mt-1 h-1.5 w-full overflow-hidden rounded-full bg-elevated">
                                <div
                                  className="h-full rounded-full"
                                  style={{ width: `${item.estimatedScore}%`, backgroundColor: meta.color }}
                                />
                              </div>
                            </>
                          ) : (
                            <span className="font-mono text-[11px] text-ink-muted">Unscored</span>
                          )}
                        </div>
                        {open ? <ChevronUp className="h-4 w-4 text-ink-muted" /> : <ChevronDown className="h-4 w-4 text-ink-muted" />}
                      </div>
                    </button>

                    {open && (
                      <div className="space-y-3 border-t border-line bg-canvas/50 px-5 py-4 text-xs">
                        <div>
                          <span className="font-semibold text-ink">Why this assessment: </span>
                          <span className="text-ink-secondary">{item.rationale}</span>
                        </div>

                        {item.evidence?.length > 0 && (
                          <div>
                            <div className="mb-1.5 font-semibold text-ink">Supporting Evidence:</div>
                            <div className="space-y-1.5">
                              {item.evidence.map((ev, i) => (
                                <div key={i} className="flex items-start gap-2 rounded-lg border border-line bg-surface px-3 py-2">
                                  <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-emerald-500" />
                                  <div>
                                    <span className="font-mono text-[10px] font-medium text-accent">{ev.sourceType}</span>
                                    <span className="mx-1.5 text-line-strong">·</span>
                                    <span className="font-medium text-ink">{ev.sourceReference}</span>
                                    <p className="mt-0.5 text-ink-secondary">{ev.summary}</p>
                                  </div>
                                </div>
                              ))}
                            </div>
                          </div>
                        )}

                        <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
                          <div className="rounded-lg border border-line bg-surface p-3">
                            <div className="mb-1 flex items-center gap-1.5 font-semibold text-amber-500">
                              <ShieldAlert className="h-3.5 w-3.5" /> Missing Evidence
                            </div>
                            <p className="text-ink-secondary">{item.missingEvidence}</p>
                          </div>
                          <div className="rounded-lg border border-line bg-surface p-3">
                            <div className="mb-1 flex items-center gap-1.5 font-semibold text-accent">
                              <Sparkles className="h-3.5 w-3.5" /> Recommendation
                            </div>
                            <p className="text-ink-secondary">{item.recommendations}</p>
                          </div>
                        </div>
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          </div>

          {/* Methodology notes */}
          <div className="ds-card space-y-1.5 p-5">
            <div className="flex items-center gap-2 text-xs font-semibold text-ink">
              <Info className="h-4 w-4 text-accent" />
              Evidence-Based Methodology
            </div>
            {(report.methodologyNotes || []).map((n, i) => (
              <p key={i} className="text-xs text-ink-secondary">• {n}</p>
            ))}
          </div>
        </>
      )}
    </div>
  );
}
