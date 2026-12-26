import { useCallback, useEffect, useState } from 'react';
import { CheckCircle2, Circle, Loader2, Map, Sparkles, Trash2 } from 'lucide-react';
import StatusBadge from '../components/common/StatusBadge';
import { roadmapService } from '../services/roadmapService';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { TARGET_ROLES, extractApiError, formatRelativeTime } from '../utils/constants';

const QUICK_PROMPTS = [
  'Prepare me for a Java Backend Developer interview',
  'Create a 30-day DSA improvement roadmap',
  'Help me improve Dynamic Programming',
  'Suggest projects to improve my Spring Boot skills',
  'Help me learn Docker and AWS',
  'Generate a roadmap based on my current skill gaps',
];

const TYPE_VARIANT = {
  TOPIC: 'neutral',
  CODING: 'accent',
  PROJECT: 'success',
  INTERVIEW: 'warning',
  MILESTONE: 'success',
};

export default function RoadmapsPage() {
  const { user } = useAuth();
  const [roadmaps, setRoadmaps] = useState([]);
  const [selectedId, setSelectedId] = useState(null);
  const [goalPrompt, setGoalPrompt] = useState('');
  const [targetRole, setTargetRole] = useState(user?.targetRole || 'Software Engineer');
  const [durationDays, setDurationDays] = useState(28);
  const [generating, setGenerating] = useState(false);
  const [loading, setLoading] = useState(true);
  const toast = useToast();

  const load = useCallback(async () => {
    try {
      const list = await roadmapService.list();
      setRoadmaps(list || []);
      if (list?.length > 0 && !selectedId) setSelectedId(list[0].id);
    } catch (err) {
      toast.error(extractApiError(err));
    } finally {
      setLoading(false);
    }
  }, [selectedId]);

  useEffect(() => {
    load();
  }, [load]);

  const handleGenerate = async (e) => {
    e.preventDefault();
    if (goalPrompt.trim().length < 5) return;
    setGenerating(true);
    try {
      const created = await roadmapService.generate({
        goalPrompt: goalPrompt.trim(),
        targetRole,
        durationDays: Number(durationDays),
      });
      setRoadmaps((prev) => [created, ...prev]);
      setSelectedId(created.id);
      setGoalPrompt('');
      toast.success(`Generated "${created.title}"!`);
    } catch (err) {
      toast.error(extractApiError(err, 'Could not generate roadmap.'));
    } finally {
      setGenerating(false);
    }
  };

  const handleToggle = async (taskId, current) => {
    try {
      const updated = await roadmapService.toggleTask(taskId, !current);
      setRoadmaps((prev) => prev.map((r) => (r.id === updated.id ? updated : r)));
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleDelete = async (id) => {
    try {
      await roadmapService.remove(id);
      setRoadmaps((prev) => {
        const next = prev.filter((r) => r.id !== id);
        if (selectedId === id) setSelectedId(next[0]?.id || null);
        return next;
      });
      toast.info('Roadmap deleted.');
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const active = roadmaps.find((r) => r.id === selectedId) || null;
  const weeks = active
    ? Array.from(new Set(active.tasks.map((t) => t.weekNumber))).sort((a, b) => a - b)
    : [];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-ink">AI Learning Roadmaps</h1>
        <p className="mt-1 text-sm text-ink-secondary">
          Personalized multi-week roadmaps grounded in your real DevScope skill gaps with interactive progress tracking.
        </p>
      </div>

      {/* Generator Card */}
      <form onSubmit={handleGenerate} className="ds-card space-y-4 p-6">
        <div className="flex flex-wrap gap-2">
          {QUICK_PROMPTS.map((q) => (
            <button
              key={q}
              type="button"
              onClick={() => setGoalPrompt(q)}
              className="rounded-full border border-line bg-canvas px-3 py-1 text-[11px] text-ink-secondary transition hover:border-accent hover:text-accent"
            >
              {q}
            </button>
          ))}
        </div>

        <div className="grid grid-cols-1 gap-3 lg:grid-cols-4">
          <div className="lg:col-span-2">
            <label className="ds-label">What do you want to prepare for?</label>
            <input
              className="ds-input"
              placeholder="e.g. Prepare me for a Java Backend interview in 4 weeks…"
              value={goalPrompt}
              onChange={(e) => setGoalPrompt(e.target.value)}
              required
            />
          </div>
          <div>
            <label className="ds-label">Target role</label>
            <select className="ds-input" value={targetRole} onChange={(e) => setTargetRole(e.target.value)}>
              {TARGET_ROLES.map((r) => <option key={r} value={r}>{r}</option>)}
            </select>
          </div>
          <div>
            <label className="ds-label">Duration (days)</label>
            <input
              type="number"
              min="7"
              max="120"
              className="ds-input"
              value={durationDays}
              onChange={(e) => setDurationDays(e.target.value)}
            />
          </div>
        </div>

        <div className="flex justify-end">
          <button type="submit" disabled={generating} className="ds-btn-primary">
            {generating ? <Loader2 className="h-4 w-4 animate-spin" /> : <Sparkles className="h-4 w-4" />}
            {generating ? 'Generating…' : 'Generate Roadmap'}
          </button>
        </div>
      </form>

      {/* Roadmaps layout */}
      {loading ? (
        <div className="h-48 animate-pulse rounded-xl border border-line bg-surface" />
      ) : roadmaps.length === 0 ? (
        <div className="ds-card flex flex-col items-center justify-center p-12 text-center">
          <Map className="h-8 w-8 text-ink-muted" />
          <p className="mt-3 text-sm font-medium text-ink">No roadmaps yet</p>
          <p className="mt-1 text-xs text-ink-secondary">Pick a quick prompt above or describe your goal to generate a structured plan.</p>
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
          {/* Roadmap selector list */}
          <div className="space-y-2.5">
            {roadmaps.map((rm) => (
              <div
                key={rm.id}
                onClick={() => setSelectedId(rm.id)}
                className={`ds-card cursor-pointer p-4 transition ${
                  rm.id === selectedId ? 'border-accent bg-accent-soft/40' : 'hover:border-line-strong'
                }`}
              >
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0">
                    <h3 className="truncate text-sm font-semibold text-ink">{rm.title}</h3>
                    <p className="mt-0.5 text-[11px] text-ink-muted">
                      {rm.targetRole} · {rm.durationDays} days · {formatRelativeTime(rm.createdAt)}
                    </p>
                  </div>
                  <button
                    onClick={(e) => { e.stopPropagation(); handleDelete(rm.id); }}
                    className="rounded p-1 text-ink-muted hover:bg-elevated hover:text-rose-500"
                    title="Delete roadmap"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
                <div className="mt-3 flex items-center justify-between text-[11px]">
                  <span className="text-ink-secondary">{rm.completedTasks} / {rm.totalTasks} tasks</span>
                  <span className="font-mono font-semibold text-accent">{Number(rm.progressPercentage).toFixed(0)}%</span>
                </div>
                <div className="mt-1.5 h-1.5 w-full overflow-hidden rounded-full bg-elevated">
                  <div className="h-full rounded-full bg-accent transition-all" style={{ width: `${rm.progressPercentage}%` }} />
                </div>
              </div>
            ))}
          </div>

          {/* Active roadmap tasks */}
          {active && (
            <div className="ds-card space-y-5 p-6 lg:col-span-2">
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-line pb-4">
                <div>
                  <h2 className="text-lg font-semibold text-ink">{active.title}</h2>
                  <p className="mt-0.5 text-xs text-ink-secondary">{active.goalPrompt}</p>
                </div>
                <StatusBadge variant={active.status === 'COMPLETED' ? 'success' : 'accent'}>
                  {Number(active.progressPercentage).toFixed(0)}% Complete
                </StatusBadge>
              </div>

              {weeks.map((w) => (
                <div key={w} className="space-y-2">
                  <div className="font-mono text-xs font-semibold uppercase tracking-wider text-accent">
                    Week {w}
                  </div>
                  {active.tasks
                    .filter((t) => t.weekNumber === w)
                    .map((task) => (
                      <button
                        key={task.id}
                        type="button"
                        onClick={() => handleToggle(task.id, task.completed)}
                        className="flex w-full items-start gap-3 rounded-lg border border-line bg-canvas/50 p-3 text-left transition hover:border-line-strong"
                      >
                        {task.completed ? (
                          <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-500" />
                        ) : (
                          <Circle className="mt-0.5 h-4 w-4 shrink-0 text-ink-muted" />
                        )}
                        <div className="min-w-0 flex-1">
                          <div className="flex flex-wrap items-center gap-2">
                            <span className={`text-sm font-medium ${task.completed ? 'text-ink-muted line-through' : 'text-ink'}`}>
                              {task.title}
                            </span>
                            <StatusBadge variant={TYPE_VARIANT[task.taskType] || 'neutral'}>{task.taskType}</StatusBadge>
                            {task.dayNumber && (
                              <span className="font-mono text-[10px] text-ink-muted">Day {task.dayNumber}</span>
                            )}
                          </div>
                          <p className="mt-1 text-xs text-ink-secondary">{task.description}</p>
                          {task.completionCriteria && (
                            <p className="mt-1 text-[11px] text-ink-muted">
                              <strong>Done when:</strong> {task.completionCriteria}
                            </p>
                          )}
                        </div>
                      </button>
                    ))}
                </div>
              ))}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
