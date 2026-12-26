import { useCallback, useEffect, useState } from 'react';
import {
  Activity,
  Award,
  Briefcase,
  Code2,
  GitBranch,
  GitPullRequest,
  Loader2,
  Map,
  Plus,
  Trash2,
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
import { timelineService } from '../services/timelineService';
import { useToast } from '../context/ToastContext';
import { extractApiError } from '../utils/constants';

const EVENT_TYPES = [
  { value: 'DEPLOYED_PROJECT', label: 'Deployed Project' },
  { value: 'CERTIFICATION', label: 'Certification' },
  { value: 'CONTEST_ACHIEVEMENT', label: 'Contest Achievement' },
  { value: 'HACKATHON', label: 'Hackathon / Award' },
  { value: 'MILESTONE', label: 'General Milestone' },
];

const ICON_MAP = {
  GITHUB_REPO: GitBranch,
  LANGUAGE: Code2,
  PULL_REQUEST: GitPullRequest,
  CODING_PLATFORM: Award,
  ROADMAP: Map,
  JOB_ANALYSIS: Briefcase,
  APPLICATION: Briefcase,
  CERTIFICATION: Award,
  DEPLOYED_PROJECT: Activity,
};

export default function GrowthTimelinePage() {
  const [data, setData] = useState({ totalMilestones: 0, monthlyProgress: [], milestones: [] });
  const [form, setForm] = useState({
    eventType: 'CERTIFICATION',
    title: '',
    description: '',
    eventDate: new Date().toISOString().slice(0, 10),
  });
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const toast = useToast();

  const load = useCallback(async () => {
    try {
      const res = await timelineService.getTimeline();
      setData(res);
    } catch (err) {
      toast.error(extractApiError(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const handleAdd = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await timelineService.addMilestone({
        eventType: form.eventType,
        title: form.title.trim(),
        description: form.description.trim() || null,
        eventDate: form.eventDate,
      });
      setForm((p) => ({ ...p, title: '', description: '' }));
      toast.success('Milestone added to your timeline!');
      await load();
    } catch (err) {
      toast.error(extractApiError(err));
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (dbId) => {
    try {
      await timelineService.deleteMilestone(dbId);
      toast.info('Milestone removed.');
      await load();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-ink">Developer Growth Timeline</h1>
        <p className="mt-1 text-sm text-ink-secondary">
          Chronological journey blending automatic milestones from your real GitHub, coding platforms, roadmaps, and custom achievements.
        </p>
      </div>

      {/* Monthly chart + Add custom milestone */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-5">
        <div className="ds-card p-6 lg:col-span-3">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-sm font-semibold text-ink">Monthly Milestone Activity</h2>
              <p className="mt-0.5 text-xs text-ink-muted">Last 6 months of tracked growth events</p>
            </div>
            <StatusBadge variant="accent">{data.totalMilestones} total</StatusBadge>
          </div>
          <div className="mt-4 h-56 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data.monthlyProgress || []} margin={{ top: 8, right: 8, left: -20, bottom: 8 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="var(--border-line)" vertical={false} />
                <XAxis dataKey="month" tick={{ fill: 'var(--text-muted)', fontSize: 11 }} tickLine={false} />
                <YAxis allowDecimals={false} tick={{ fill: 'var(--text-muted)', fontSize: 11 }} axisLine={false} tickLine={false} />
                <Tooltip
                  contentStyle={{
                    backgroundColor: 'var(--bg-surface)',
                    border: '1px solid var(--border-strong)',
                    borderRadius: '0.5rem',
                    fontSize: '12px',
                  }}
                />
                <Bar dataKey="milestones" name="Milestones" fill="#10b981" radius={[6, 6, 0, 0]} maxBarSize={44} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <form onSubmit={handleAdd} className="ds-card space-y-3 p-6 lg:col-span-2">
          <h2 className="text-sm font-semibold text-ink">Add Custom Milestone</h2>
          <div className="grid grid-cols-2 gap-2.5">
            <select
              className="ds-input py-2 text-xs"
              value={form.eventType}
              onChange={(e) => setForm((p) => ({ ...p, eventType: e.target.value }))}
            >
              {EVENT_TYPES.map((t) => <option key={t.value} value={t.value}>{t.label}</option>)}
            </select>
            <input
              type="date"
              className="ds-input py-2 text-xs"
              value={form.eventDate}
              onChange={(e) => setForm((p) => ({ ...p, eventDate: e.target.value }))}
              required
            />
          </div>
          <input
            className="ds-input py-2 text-xs"
            placeholder="e.g. AWS Cloud Practitioner Certified"
            value={form.title}
            onChange={(e) => setForm((p) => ({ ...p, title: e.target.value }))}
            required
          />
          <input
            className="ds-input py-2 text-xs"
            placeholder="Short description (optional)"
            value={form.description}
            onChange={(e) => setForm((p) => ({ ...p, description: e.target.value }))}
          />
          <button type="submit" disabled={saving} className="ds-btn-primary w-full py-2 text-xs">
            {saving ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <Plus className="h-3.5 w-3.5" />}
            Log Milestone
          </button>
        </form>
      </div>

      {/* Timeline feed */}
      <div className="ds-card p-6">
        <h2 className="mb-5 text-sm font-semibold text-ink">Growth Journey</h2>
        {loading ? (
          <div className="py-8 text-center text-xs text-ink-muted">Loading timeline…</div>
        ) : (
          <div className="relative space-y-5 border-l border-line pl-6">
            {(data.milestones || []).map((m) => {
              const Icon = ICON_MAP[m.eventType] || Activity;
              return (
                <div key={m.id} className="relative">
                  <div className="absolute -left-[35px] top-0.5 flex h-6 w-6 items-center justify-center rounded-full border border-line bg-surface text-accent">
                    <Icon className="h-3 w-3" />
                  </div>
                  <div className="flex items-start justify-between gap-3 rounded-lg border border-line bg-canvas/50 p-3.5">
                    <div className="min-w-0">
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="text-sm font-medium text-ink">{m.title}</span>
                        <StatusBadge variant={m.source === 'CUSTOM' ? 'success' : 'neutral'}>
                          {m.eventType.replace(/_/g, ' ')}
                        </StatusBadge>
                      </div>
                      {m.description && (
                        <p className="mt-1 text-xs text-ink-secondary">{m.description}</p>
                      )}
                    </div>
                    <div className="flex shrink-0 items-center gap-2">
                      <span className="font-mono text-[11px] text-ink-muted">{m.eventDate}</span>
                      {m.source === 'CUSTOM' && m.dbId && (
                        <button
                          onClick={() => handleDelete(m.dbId)}
                          className="rounded p-1 text-ink-muted hover:bg-elevated hover:text-rose-500"
                          title="Delete milestone"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                      )}
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}
