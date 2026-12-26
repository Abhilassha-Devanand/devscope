import { useCallback, useEffect, useState } from 'react';
import {
  CheckCircle2,
  FileSearch,
  History,
  Loader2,
  Rocket,
  Sparkles,
  Trash2,
} from 'lucide-react';
import StatusBadge from '../components/common/StatusBadge';
import { jobService } from '../services/jobService';
import { useToast } from '../context/ToastContext';
import { extractApiError, formatRelativeTime } from '../utils/constants';

function MatchGroup({ title, variant, items, onConfirm }) {
  if (!items || items.length === 0) return null;
  return (
    <div className="ds-card p-5">
      <div className="mb-3 flex items-center justify-between">
        <h3 className="text-xs font-semibold uppercase tracking-wider text-ink-muted">{title}</h3>
        <StatusBadge variant={variant}>{items.length}</StatusBadge>
      </div>
      <div className="space-y-2.5">
        {items.map((item) => (
          <div key={`${item.skill}-${item.requirement_type}`} className="rounded-lg border border-line bg-canvas/50 p-3">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <span className="text-sm font-medium text-ink">{item.skill}</span>
                <span className="rounded bg-elevated px-1.5 py-0.5 font-mono text-[10px] text-ink-muted">
                  {item.requirement_type}
                </span>
              </div>
              {onConfirm && (
                <button
                  type="button"
                  onClick={() => onConfirm(item.skill)}
                  className="rounded-md border border-line bg-surface px-2 py-1 text-[11px] font-medium text-accent transition hover:bg-accent-soft"
                >
                  + I know this
                </button>
              )}
            </div>
            <p className="mt-1 text-xs text-ink-secondary">{item.reason}</p>
          </div>
        ))}
      </div>
    </div>
  );
}

export default function JobAnalyzerPage() {
  const [companyName, setCompanyName] = useState('');
  const [jobTitle, setJobTitle] = useState('');
  const [rawDescription, setRawDescription] = useState('');
  const [analyzing, setAnalyzing] = useState(false);
  const [preparing, setPreparing] = useState(false);
  const [report, setReport] = useState(null);
  const [history, setHistory] = useState([]);
  const toast = useToast();

  const loadHistory = useCallback(async () => {
    try {
      const list = await jobService.getHistory();
      setHistory(list || []);
    } catch {
      // Non-blocking
    }
  }, []);

  useEffect(() => {
    loadHistory();
  }, [loadHistory]);

  const handleAnalyze = async (e) => {
    e.preventDefault();
    if (rawDescription.trim().length < 20) {
      toast.error('Please paste a full job description (at least 20 characters).');
      return;
    }
    setAnalyzing(true);
    try {
      const data = await jobService.analyze({
        companyName: companyName.trim() || null,
        jobTitle: jobTitle.trim() || null,
        rawDescription: rawDescription.trim(),
      });
      setReport(data);
      toast.success(`Analyzed "${data.jobTitle}" — ${Number(data.matchPercentage).toFixed(0)}% match!`);
      await loadHistory();
    } catch (err) {
      toast.error(extractApiError(err, 'Job description analysis failed.'));
    } finally {
      setAnalyzing(false);
    }
  };

  const handlePrepare = async () => {
    if (!report?.jobId) return;
    setPreparing(true);
    try {
      const data = await jobService.prepare(report.jobId);
      setReport(data);
      toast.success('Personalized preparation plan generated!');
      await loadHistory();
    } catch (err) {
      toast.error(extractApiError(err, 'Could not generate preparation plan.'));
    } finally {
      setPreparing(false);
    }
  };

  const handleConfirmSkill = async (skillName) => {
    if (!report?.jobId) return;
    try {
      const data = await jobService.confirmSkill(report.jobId, skillName);
      setReport(data);
      toast.success(`Confirmed "${skillName}" in your profile and re-scored match!`);
      await loadHistory();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleOpenSaved = async (jobId) => {
    try {
      const data = await jobService.getReport(jobId);
      setReport(data);
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleDelete = async (jobId, e) => {
    e.stopPropagation();
    try {
      await jobService.remove(jobId);
      setHistory((prev) => prev.filter((h) => h.jobId !== jobId));
      if (report?.jobId === jobId) setReport(null);
      toast.info('Job analysis deleted.');
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const meta = report?.extractedMetadata || {};
  const prep = report?.preparationPlan;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-ink">AI Job Description Analyzer</h1>
        <p className="mt-1 text-sm text-ink-secondary">
          Paste any job description to extract requirements, inspect honest evidence-based gaps, and build a targeted prep plan.
        </p>
      </div>

      {/* Paste JD Form */}
      <form onSubmit={handleAnalyze} className="ds-card space-y-4 p-6">
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div>
            <label className="ds-label">Company name (optional)</label>
            <input
              className="ds-input"
              placeholder="e.g. Stripe, Atlassian, Amazon"
              value={companyName}
              onChange={(e) => setCompanyName(e.target.value)}
            />
          </div>
          <div>
            <label className="ds-label">Job title (auto-detected if blank)</label>
            <input
              className="ds-input"
              placeholder="e.g. Java Backend Engineer"
              value={jobTitle}
              onChange={(e) => setJobTitle(e.target.value)}
            />
          </div>
        </div>
        <div>
          <label className="ds-label">Paste entire job description</label>
          <textarea
            rows={7}
            className="ds-input font-mono text-xs leading-relaxed"
            placeholder="Paste responsibilities, required qualifications, preferred skills, tools, and experience requirements…"
            value={rawDescription}
            onChange={(e) => setRawDescription(e.target.value)}
            required
          />
        </div>
        <div className="flex justify-end">
          <button type="submit" disabled={analyzing} className="ds-btn-primary">
            {analyzing ? <Loader2 className="h-4 w-4 animate-spin" /> : <FileSearch className="h-4 w-4" />}
            {analyzing ? 'Analyzing JD…' : 'Analyze Job Description'}
          </button>
        </div>
      </form>

      {/* Compatibility Report */}
      {report && (
        <div className="space-y-6">
          {/* Header & Score */}
          <div className="ds-card flex flex-col justify-between gap-5 p-6 lg:flex-row lg:items-center">
            <div className="min-w-0 flex-1">
              <div className="flex flex-wrap items-center gap-2">
                <h2 className="text-xl font-semibold text-ink">{report.jobTitle}</h2>
                {report.companyName && <StatusBadge variant="neutral">{report.companyName}</StatusBadge>}
              </div>
              <p className="mt-1.5 text-sm leading-relaxed text-ink-secondary">{report.aiSummary}</p>
              <div className="mt-3 flex flex-wrap gap-4 text-xs text-ink-muted">
                <span><strong className="text-ink">Experience:</strong> {report.experienceRequirements}</span>
                <span><strong className="text-ink">Education:</strong> {report.educationRequirements}</span>
              </div>
            </div>

            <div className="flex shrink-0 flex-col items-start gap-3 sm:flex-row sm:items-center">
              <div className="rounded-xl border border-line bg-canvas px-5 py-3 text-center">
                <div className="text-[10px] font-semibold uppercase tracking-wider text-ink-muted">Skill Match</div>
                <div className="mt-0.5 text-3xl font-bold text-accent">
                  {Number(report.matchPercentage).toFixed(0)}%
                </div>
              </div>
              <button onClick={handlePrepare} disabled={preparing} className="ds-btn-primary py-3">
                {preparing ? <Loader2 className="h-4 w-4 animate-spin" /> : <Rocket className="h-4 w-4" />}
                {preparing ? 'Building Plan…' : 'PREPARE ME FOR THIS JOB'}
              </button>
            </div>
          </div>

          {/* Experience Gap */}
          <div className="ds-card p-4 text-xs text-ink-secondary">
            <strong className="text-ink">Experience check:</strong> {report.experienceGaps}
          </div>

          {/* Skill Match Columns */}
          <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
            <MatchGroup title="Matched With Evidence" variant="success" items={report.matchedSkills} />
            <MatchGroup title="Partially Matched (Self-Reported)" variant="accent" items={report.partiallyMatchedSkills} />
            <MatchGroup
              title="Missing Required Skills"
              variant="danger"
              items={report.missingSkills}
              onConfirm={handleConfirmSkill}
            />
            <MatchGroup
              title="Insufficient Evidence (Preferred)"
              variant="warning"
              items={report.insufficientEvidenceSkills}
              onConfirm={handleConfirmSkill}
            />
          </div>

          {/* Extracted Metadata */}
          <div className="ds-card grid grid-cols-1 gap-5 p-6 md:grid-cols-2">
            <div>
              <h3 className="mb-2 text-xs font-semibold uppercase tracking-wider text-ink-muted">Key Responsibilities</h3>
              <ul className="space-y-1.5 text-xs leading-relaxed text-ink-secondary">
                {(meta.responsibilities || []).map((r, i) => (
                  <li key={i}>• {r}</li>
                ))}
              </ul>
            </div>
            <div>
              <h3 className="mb-2 text-xs font-semibold uppercase tracking-wider text-ink-muted">Important Keywords</h3>
              <div className="flex flex-wrap gap-1.5">
                {(meta.importantKeywords || []).map((kw) => (
                  <span key={kw} className="rounded-md border border-line bg-elevated px-2.5 py-1 text-xs text-ink-secondary">
                    {kw}
                  </span>
                ))}
              </div>
              {meta.recommendedImprovements?.length > 0 && (
                <div className="mt-4 space-y-1 text-xs text-ink-secondary">
                  <div className="font-semibold text-ink">Recommended Improvements</div>
                  {meta.recommendedImprovements.map((imp, i) => (
                    <p key={i}>• {imp}</p>
                  ))}
                </div>
              )}
            </div>
          </div>

          {/* Personalized Job Preparation Plan */}
          {prep && (
            <div className="ds-card space-y-6 border-accent/30 p-6">
              <div className="flex items-center gap-2">
                <Sparkles className="h-5 w-5 text-accent" />
                <h2 className="text-lg font-semibold text-ink">Personalized Preparation Plan</h2>
              </div>

              <div>
                <div className="mb-2 text-xs font-semibold uppercase tracking-wider text-ink-muted">Priority Skills</div>
                <div className="flex flex-wrap gap-2">
                  {(prep.priority_skills || []).map((s) => (
                    <StatusBadge key={s} variant="accent">{s}</StatusBadge>
                  ))}
                </div>
              </div>

              <div className="grid grid-cols-1 gap-4 lg:grid-cols-3">
                {(prep.weekly_schedule || []).map((w) => (
                  <div key={w.week} className="rounded-xl border border-line bg-canvas/50 p-4">
                    <div className="font-mono text-[11px] font-semibold text-accent">Week {w.week}</div>
                    <div className="mt-0.5 text-sm font-medium text-ink">{w.focus}</div>
                    <ul className="mt-3 space-y-1.5 text-xs text-ink-secondary">
                      {(w.tasks || []).map((t, i) => (
                        <li key={i} className="flex items-start gap-2">
                          <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-emerald-500" />
                          <span>{t}</span>
                        </li>
                      ))}
                    </ul>
                  </div>
                ))}
              </div>

              <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
                <div className="rounded-xl border border-line bg-canvas/40 p-4">
                  <h3 className="mb-2 text-xs font-semibold uppercase tracking-wider text-ink-muted">Technical Interview Questions</h3>
                  <ul className="space-y-1.5 text-xs leading-relaxed text-ink-secondary">
                    {(prep.technical_interview_questions || []).map((q, i) => <li key={i}>• {q}</li>)}
                  </ul>
                </div>
                <div className="rounded-xl border border-line bg-canvas/40 p-4">
                  <h3 className="mb-2 text-xs font-semibold uppercase tracking-wider text-ink-muted">Mock Interview & Projects</h3>
                  <ul className="space-y-1.5 text-xs leading-relaxed text-ink-secondary">
                    {(prep.project_recommendations || []).map((p, i) => <li key={`p-${i}`}>• <strong>Project:</strong> {p}</li>)}
                    {(prep.mock_interview_questions || []).map((m, i) => <li key={`m-${i}`}>• {m}</li>)}
                  </ul>
                </div>
              </div>
            </div>
          )}
        </div>
      )}

      {/* Saved History */}
      {history.length > 0 && (
        <div className="ds-card p-5">
          <div className="mb-3 flex items-center gap-2 text-sm font-semibold text-ink">
            <History className="h-4 w-4 text-ink-muted" /> Saved Job Analyses
          </div>
          <div className="divide-y divide-line">
            {history.map((h) => (
              <div
                key={h.jobId}
                onClick={() => handleOpenSaved(h.jobId)}
                className="flex cursor-pointer items-center justify-between gap-3 py-2.5 transition hover:bg-elevated/40"
              >
                <div className="min-w-0">
                  <div className="flex items-center gap-2">
                    <span className="truncate text-sm font-medium text-ink">{h.jobTitle}</span>
                    {h.companyName && <StatusBadge variant="neutral">{h.companyName}</StatusBadge>}
                    <StatusBadge variant="accent">{Number(h.matchPercentage).toFixed(0)}% match</StatusBadge>
                    {h.hasPrepPlan && <StatusBadge variant="success">Prep Ready</StatusBadge>}
                  </div>
                  <p className="mt-0.5 text-xs text-ink-muted">{h.missingCount} missing required skill(s)</p>
                </div>
                <div className="flex shrink-0 items-center gap-2">
                  <span className="font-mono text-[10px] text-ink-muted">{formatRelativeTime(h.createdAt)}</span>
                  <button
                    onClick={(e) => handleDelete(h.jobId, e)}
                    className="rounded p-1 text-ink-muted hover:bg-elevated hover:text-rose-500"
                    title="Delete analysis"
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
