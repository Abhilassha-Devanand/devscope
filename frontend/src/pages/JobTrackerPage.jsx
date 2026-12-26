import { useCallback, useEffect, useState } from 'react';
import { Briefcase, Loader2, Plus, Trash2 } from 'lucide-react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import StatusBadge from '../components/common/StatusBadge';
import { applicationService } from '../services/applicationService';
import { jobService } from '../services/jobService';
import { useToast } from '../context/ToastContext';
import { extractApiError } from '../utils/constants';

const STATUSES = [
  { key: 'INTERESTED', label: 'Interested', color: '#71717a', variant: 'neutral' },
  { key: 'PREPARING', label: 'Preparing', color: '#6366f1', variant: 'accent' },
  { key: 'APPLIED', label: 'Applied', color: '#06b6d4', variant: 'accent' },
  { key: 'INTERVIEW_SCHEDULED', label: 'Interview', color: '#f59e0b', variant: 'warning' },
  { key: 'REJECTED', label: 'Rejected', color: '#ef4444', variant: 'danger' },
  { key: 'SELECTED', label: 'Selected', color: '#10b981', variant: 'success' },
];

export default function JobTrackerPage() {
  const [dashboard, setDashboard] = useState({ totalApplications: 0, statusCounts: {}, applications: [] });
  const [savedJobs, setSavedJobs] = useState([]);
  const [filterStatus, setFilterStatus] = useState('ALL');
  const [form, setForm] = useState({
    jobDescriptionId: '',
    companyName: '',
    jobTitle: '',
    applicationStatus: 'INTERESTED',
    preparationStatus: 'NOT_STARTED',
    appliedDate: '',
    notes: '',
  });
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const toast = useToast();

  const load = useCallback(async () => {
    try {
      const [dash, jobs] = await Promise.all([
        applicationService.list(),
        jobService.getHistory().catch(() => []),
      ]);
      setDashboard(dash);
      setSavedJobs(jobs || []);
    } catch (err) {
      toast.error(extractApiError(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const handleImportJob = (jobId) => {
    const picked = savedJobs.find((j) => String(j.jobId) === jobId);
    if (!picked) {
      setForm((p) => ({ ...p, jobDescriptionId: '' }));
      return;
    }
    setForm((p) => ({
      ...p,
      jobDescriptionId: String(picked.jobId),
      companyName: picked.companyName || p.companyName,
      jobTitle: picked.jobTitle || p.jobTitle,
      preparationStatus: picked.hasPrepPlan ? 'IN_PROGRESS' : 'NOT_STARTED',
    }));
  };

  const handleCreate = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await applicationService.create({
        jobDescriptionId: form.jobDescriptionId ? Number(form.jobDescriptionId) : null,
        companyName: form.companyName.trim(),
        jobTitle: form.jobTitle.trim(),
        applicationStatus: form.applicationStatus,
        preparationStatus: form.preparationStatus,
        appliedDate: form.appliedDate || null,
        notes: form.notes.trim() || null,
      });
      setForm({
        jobDescriptionId: '',
        companyName: '',
        jobTitle: '',
        applicationStatus: 'INTERESTED',
        preparationStatus: 'NOT_STARTED',
        appliedDate: '',
        notes: '',
      });
      toast.success('Application added to tracker.');
      await load();
    } catch (err) {
      toast.error(extractApiError(err));
    } finally {
      setSaving(false);
    }
  };

  const handleStatusChange = async (id, nextStatus) => {
    try {
      await applicationService.update(id, { applicationStatus: nextStatus });
      toast.success('Status updated.');
      await load();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleDelete = async (id) => {
    try {
      await applicationService.remove(id);
      toast.info('Application removed.');
      await load();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const chartData = STATUSES.map((s) => ({
    name: s.label,
    count: dashboard.statusCounts?.[s.key] || 0,
    color: s.color,
  }));

  const visibleApps = (dashboard.applications || []).filter(
    (a) => filterStatus === 'ALL' || a.applicationStatus === filterStatus
  );

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-ink">Job Application Tracker</h1>
        <p className="mt-1 text-sm text-ink-secondary">
          Track saved job analyses from Interested to Selected with live funnel analytics.
        </p>
      </div>

      {/* KPI Strip */}
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-4 lg:grid-cols-7">
        <div className="ds-card p-4">
          <div className="text-[11px] text-ink-muted">Total</div>
          <div className="mt-1 text-2xl font-semibold text-ink">{dashboard.totalApplications}</div>
        </div>
        {STATUSES.map((s) => (
          <div key={s.key} className="ds-card p-4">
            <div className="text-[11px] text-ink-muted">{s.label}</div>
            <div className="mt-1 text-2xl font-semibold text-ink">{dashboard.statusCounts?.[s.key] || 0}</div>
          </div>
        ))}
      </div>

      {/* Funnel Chart + Add Form */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-5">
        <div className="ds-card p-6 lg:col-span-2">
          <h2 className="text-sm font-semibold text-ink">Application Funnel</h2>
          <p className="mt-0.5 text-xs text-ink-muted">Current distribution across stages</p>
          <div className="mt-4 h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={chartData} margin={{ top: 8, right: 8, left: -20, bottom: 8 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="var(--border-line)" vertical={false} />
                <XAxis dataKey="name" tick={{ fill: 'var(--text-muted)', fontSize: 10 }} tickLine={false} />
                <YAxis allowDecimals={false} tick={{ fill: 'var(--text-muted)', fontSize: 11 }} axisLine={false} tickLine={false} />
                <Tooltip
                  contentStyle={{
                    backgroundColor: 'var(--bg-surface)',
                    border: '1px solid var(--border-strong)',
                    borderRadius: '0.5rem',
                    fontSize: '12px',
                  }}
                />
                <Bar dataKey="count" radius={[6, 6, 0, 0]} maxBarSize={42}>
                  {chartData.map((entry) => (
                    <Cell key={entry.name} fill={entry.color} />
                  ))}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <form onSubmit={handleCreate} className="ds-card space-y-3.5 p-6 lg:col-span-3">
          <h2 className="text-sm font-semibold text-ink">Add Job Application</h2>
          {savedJobs.length > 0 && (
            <div>
              <label className="ds-label">Import from saved Job Analysis (optional)</label>
              <select
                className="ds-input py-2 text-xs"
                value={form.jobDescriptionId}
                onChange={(e) => handleImportJob(e.target.value)}
              >
                <option value="">— Enter manually —</option>
                {savedJobs.map((j) => (
                  <option key={j.jobId} value={j.jobId}>
                    {j.jobTitle}{j.companyName ? ` @ ${j.companyName}` : ''} ({Number(j.matchPercentage).toFixed(0)}% match)
                  </option>
                ))}
              </select>
            </div>
          )}
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div>
              <label className="ds-label">Company name</label>
              <input
                className="ds-input py-2 text-xs"
                placeholder="e.g. Atlassian"
                value={form.companyName}
                onChange={(e) => setForm((p) => ({ ...p, companyName: e.target.value }))}
                required
              />
            </div>
            <div>
              <label className="ds-label">Job title</label>
              <input
                className="ds-input py-2 text-xs"
                placeholder="e.g. Software Engineer"
                value={form.jobTitle}
                onChange={(e) => setForm((p) => ({ ...p, jobTitle: e.target.value }))}
                required
              />
            </div>
            <div>
              <label className="ds-label">Application status</label>
              <select
                className="ds-input py-2 text-xs"
                value={form.applicationStatus}
                onChange={(e) => setForm((p) => ({ ...p, applicationStatus: e.target.value }))}
              >
                {STATUSES.map((s) => <option key={s.key} value={s.key}>{s.label}</option>)}
              </select>
            </div>
            <div>
              <label className="ds-label">Applied date (optional)</label>
              <input
                type="date"
                className="ds-input py-2 text-xs"
                value={form.appliedDate}
                onChange={(e) => setForm((p) => ({ ...p, appliedDate: e.target.value }))}
              />
            </div>
          </div>
          <div>
            <label className="ds-label">Personal notes</label>
            <input
              className="ds-input py-2 text-xs"
              placeholder="Referral contact, round dates, follow-up reminders…"
              value={form.notes}
              onChange={(e) => setForm((p) => ({ ...p, notes: e.target.value }))}
            />
          </div>
          <div className="flex justify-end">
            <button type="submit" disabled={saving} className="ds-btn-primary py-2 text-xs">
              {saving ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <Plus className="h-3.5 w-3.5" />}
              Add Application
            </button>
          </div>
        </form>
      </div>

      {/* Applications Table */}
      <div className="ds-card overflow-hidden">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-line p-5">
          <h2 className="text-sm font-semibold text-ink">Applications ({visibleApps.length})</h2>
          <select
            className="ds-input w-44 py-2 text-xs"
            value={filterStatus}
            onChange={(e) => setFilterStatus(e.target.value)}
          >
            <option value="ALL">All statuses</option>
            {STATUSES.map((s) => <option key={s.key} value={s.key}>{s.label}</option>)}
          </select>
        </div>

        {loading ? (
          <div className="p-8 text-center text-xs text-ink-muted">Loading applications…</div>
        ) : visibleApps.length === 0 ? (
          <div className="flex flex-col items-center justify-center p-12 text-center">
            <Briefcase className="h-7 w-7 text-ink-muted" />
            <p className="mt-3 text-sm font-medium text-ink">No applications tracked yet</p>
            <p className="mt-1 text-xs text-ink-secondary">Import a saved Job Analysis above or add a role manually.</p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="border-b border-line bg-canvas/60 text-[11px] uppercase tracking-wider text-ink-muted">
                <tr>
                  <th className="px-5 py-3 font-medium">Role & Company</th>
                  <th className="px-4 py-3 font-medium">Match</th>
                  <th className="px-4 py-3 font-medium">Status</th>
                  <th className="px-4 py-3 font-medium">Applied</th>
                  <th className="px-4 py-3 font-medium">Notes</th>
                  <th className="px-5 py-3 text-right font-medium">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-line">
                {visibleApps.map((app) => (
                  <tr key={app.id} className="hover:bg-elevated/40">
                    <td className="px-5 py-3.5">
                      <div className="font-medium text-ink">{app.jobTitle}</div>
                      <div className="text-[11px] text-ink-muted">{app.companyName}</div>
                    </td>
                    <td className="px-4 py-3.5">
                      {app.matchPercentage != null ? (
                        <StatusBadge variant="accent">{Number(app.matchPercentage).toFixed(0)}%</StatusBadge>
                      ) : (
                        <span className="text-ink-muted">—</span>
                      )}
                    </td>
                    <td className="px-4 py-3.5">
                      <select
                        className="rounded-lg border border-line bg-canvas px-2.5 py-1 text-[11px] text-ink"
                        value={app.applicationStatus}
                        onChange={(e) => handleStatusChange(app.id, e.target.value)}
                      >
                        {STATUSES.map((s) => <option key={s.key} value={s.key}>{s.label}</option>)}
                      </select>
                    </td>
                    <td className="px-4 py-3.5 font-mono text-[11px] text-ink-muted">
                      {app.appliedDate || '—'}
                    </td>
                    <td className="max-w-xs truncate px-4 py-3.5 text-ink-secondary">
                      {app.notes || '—'}
                    </td>
                    <td className="px-5 py-3.5 text-right">
                      <button
                        onClick={() => handleDelete(app.id)}
                        className="rounded p-1.5 text-ink-muted hover:bg-elevated hover:text-rose-500"
                        title="Delete application"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
