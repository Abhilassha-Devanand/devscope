import { useCallback, useEffect, useState } from 'react';
import { Loader2, Plus, Save, Trash2 } from 'lucide-react';
import StatusBadge from '../components/common/StatusBadge';
import { profileService } from '../services/profileService';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import {
  PROFICIENCY_LEVELS,
  SKILL_CATEGORY_LABELS,
  TARGET_ROLES,
  extractApiError,
  formatCategoryLabel,
} from '../utils/constants';

export default function ProfilePage() {
  const [profile, setProfile] = useState(null);
  const [catalog, setCatalog] = useState([]);
  const [form, setForm] = useState({});
  const [skillForm, setSkillForm] = useState({
    skillName: '',
    category: 'SOFTWARE_ENGINEERING',
    customCategory: '',
    proficiencyLevel: 'INTERMEDIATE',
    yearsUsed: '',
  });
  const [showSuggestions, setShowSuggestions] = useState(false);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [addingSkill, setAddingSkill] = useState(false);

  const { refreshUser } = useAuth();
  const toast = useToast();

  const loadData = useCallback(async () => {
    try {
      const [p, c] = await Promise.all([profileService.getProfile(), profileService.getSkillCatalog()]);
      setProfile(p);
      setCatalog(c);
      setForm({
        fullName: p.fullName || '',
        bio: p.bio || '',
        location: p.location || '',
        avatarUrl: p.avatarUrl || '',
        targetRole: p.targetRole || 'Software Engineer',
        experienceYears: p.experienceYears ?? '',
        websiteUrl: p.websiteUrl || '',
        linkedinUrl: p.linkedinUrl || '',
        githubUsername: p.githubUsername || '',
        leetcodeUsername: p.leetcodeUsername || '',
        codeforcesHandle: p.codeforcesHandle || '',
        isPublic: Boolean(p.isPublic),
      });
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to load profile.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = {
        ...form,
        experienceYears: form.experienceYears === '' ? null : Number(form.experienceYears),
      };
      const updated = await profileService.updateProfile(payload);
      setProfile(updated);
      await refreshUser();
      toast.success('Profile updated successfully.');
    } catch (err) {
      toast.error(extractApiError(err, 'Could not update profile.'));
    } finally {
      setSaving(false);
    }
  };

  const trimmedSkillName = skillForm.skillName.trim();
  const exactCatalogMatch = catalog.find(
    (s) => s.name.toLowerCase() === trimmedSkillName.toLowerCase()
  );
  const filteredSuggestions = trimmedSkillName
    ? catalog.filter((s) => s.name.toLowerCase().includes(trimmedSkillName.toLowerCase())).slice(0, 8)
    : catalog.slice(0, 8);

  const handleAddSkill = async (e) => {
    e.preventDefault();
    if (!trimmedSkillName) {
      toast.error('Please enter a skill name.');
      return;
    }
    setAddingSkill(true);
    try {
      const chosenCategory =
        skillForm.category === '__CUSTOM__'
          ? skillForm.customCategory.trim().toUpperCase().replace(/[^A-Z0-9]+/g, '_').replace(/^_|_$/g, '') || 'OTHER'
          : skillForm.category;

      const payload = exactCatalogMatch
        ? {
            skillId: exactCatalogMatch.id,
            proficiencyLevel: skillForm.proficiencyLevel,
            yearsUsed: skillForm.yearsUsed === '' ? null : Number(skillForm.yearsUsed),
            isUserConfirmed: true,
          }
        : {
            skillName: trimmedSkillName,
            category: chosenCategory,
            proficiencyLevel: skillForm.proficiencyLevel,
            yearsUsed: skillForm.yearsUsed === '' ? null : Number(skillForm.yearsUsed),
            isUserConfirmed: true,
          };
      await profileService.upsertSkill(payload);
      toast.success(exactCatalogMatch ? `Saved ${exactCatalogMatch.name}.` : `Added custom skill "${trimmedSkillName}".`);
      setSkillForm((prev) => ({ ...prev, skillName: '', customCategory: '', yearsUsed: '' }));
      setShowSuggestions(false);
      await loadData();
    } catch (err) {
      toast.error(extractApiError(err, 'Could not save skill.'));
    } finally {
      setAddingSkill(false);
    }
  };

  const handleRemoveSkill = async (userSkillId) => {
    try {
      await profileService.deleteSkill(userSkillId);
      toast.info('Skill removed.');
      setProfile((prev) => ({
        ...prev,
        skills: prev.skills.filter((s) => s.id !== userSkillId),
      }));
    } catch (err) {
      toast.error(extractApiError(err, 'Could not remove skill.'));
    }
  };

  if (loading) {
    return (
      <div className="flex items-center gap-2 py-12 text-sm text-ink-secondary">
        <Loader2 className="h-4 w-4 animate-spin text-accent" />
        Loading profile…
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-ink">Developer Profile</h1>
        <p className="mt-1 text-sm text-ink-secondary">
          Manage your identity, target role, platform handles, and self-reported skills.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        {/* Profile form */}
        <form onSubmit={handleSaveProfile} className="ds-card space-y-5 p-6 lg:col-span-2">
          <div className="flex items-center justify-between border-b border-line pb-4">
            <div>
              <h2 className="text-sm font-semibold text-ink">Profile Details</h2>
              <p className="text-xs text-ink-muted">@{profile?.username} · {profile?.email}</p>
            </div>
            <label className="flex cursor-pointer items-center gap-2 text-xs text-ink-secondary">
              <input
                type="checkbox"
                checked={form.isPublic}
                onChange={(e) => setForm((p) => ({ ...p, isPublic: e.target.checked }))}
                className="h-4 w-4 rounded border-line accent-indigo-500"
              />
              Allow public comparison
            </label>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="ds-label">Full name</label>
              <input
                className="ds-input"
                value={form.fullName}
                onChange={(e) => setForm((p) => ({ ...p, fullName: e.target.value }))}
              />
            </div>
            <div>
              <label className="ds-label">Target developer role</label>
              <select
                className="ds-input"
                value={form.targetRole}
                onChange={(e) => setForm((p) => ({ ...p, targetRole: e.target.value }))}
              >
                {TARGET_ROLES.map((r) => (
                  <option key={r} value={r}>{r}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="ds-label">Location</label>
              <input
                className="ds-input"
                placeholder="Bengaluru, India"
                value={form.location}
                onChange={(e) => setForm((p) => ({ ...p, location: e.target.value }))}
              />
            </div>
            <div>
              <label className="ds-label">Years of experience</label>
              <input
                type="number"
                step="0.5"
                min="0"
                max="60"
                className="ds-input"
                placeholder="e.g. 1.5"
                value={form.experienceYears}
                onChange={(e) => setForm((p) => ({ ...p, experienceYears: e.target.value }))}
              />
            </div>
          </div>

          <div>
            <label className="ds-label">Bio</label>
            <textarea
              rows={3}
              className="ds-input resize-none"
              placeholder="Tell recruiters and DevScope's AI about your engineering focus…"
              value={form.bio}
              onChange={(e) => setForm((p) => ({ ...p, bio: e.target.value }))}
            />
          </div>

          <div className="border-t border-line pt-4">
            <h3 className="mb-3 text-xs font-semibold uppercase tracking-wider text-ink-muted">
              Platform Handles
            </h3>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
              <div>
                <label className="ds-label">GitHub username</label>
                <input
                  className="ds-input font-mono text-xs"
                  placeholder="octocat"
                  value={form.githubUsername}
                  onChange={(e) => setForm((p) => ({ ...p, githubUsername: e.target.value }))}
                />
              </div>
              <div>
                <label className="ds-label">LeetCode username</label>
                <input
                  className="ds-input font-mono text-xs"
                  placeholder="handle"
                  value={form.leetcodeUsername}
                  onChange={(e) => setForm((p) => ({ ...p, leetcodeUsername: e.target.value }))}
                />
              </div>
              <div>
                <label className="ds-label">Codeforces handle</label>
                <input
                  className="ds-input font-mono text-xs"
                  placeholder="tourist"
                  value={form.codeforcesHandle}
                  onChange={(e) => setForm((p) => ({ ...p, codeforcesHandle: e.target.value }))}
                />
              </div>
            </div>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="ds-label">Website / Portfolio URL</label>
              <input
                className="ds-input"
                placeholder="https://…"
                value={form.websiteUrl}
                onChange={(e) => setForm((p) => ({ ...p, websiteUrl: e.target.value }))}
              />
            </div>
            <div>
              <label className="ds-label">LinkedIn URL</label>
              <input
                className="ds-input"
                placeholder="https://linkedin.com/in/…"
                value={form.linkedinUrl}
                onChange={(e) => setForm((p) => ({ ...p, linkedinUrl: e.target.value }))}
              />
            </div>
          </div>

          <div className="flex justify-end pt-2">
            <button type="submit" disabled={saving} className="ds-btn-primary">
              {saving ? <Loader2 className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />}
              Save profile
            </button>
          </div>
        </form>

        {/* Skills panel */}
        <div className="ds-card flex flex-col p-6">
          <h2 className="text-sm font-semibold text-ink">Technical Skills</h2>
          <p className="mt-0.5 text-xs text-ink-muted">
            Type any skill or pick a suggestion. Marked as <code className="font-mono">SELF_REPORTED</code> until corroborated by GitHub or coding platform evidence.
          </p>

          <form onSubmit={handleAddSkill} className="mt-4 space-y-3 rounded-lg border border-line bg-canvas/50 p-3.5">
            <div className="relative">
              <label className="ds-label">Skill name (type new or pick existing)</label>
              <input
                type="text"
                className="ds-input py-2 text-xs"
                placeholder="e.g. Rust, Kafka, PyTorch, Spring Boot…"
                value={skillForm.skillName}
                onFocus={() => setShowSuggestions(true)}
                onBlur={() => setTimeout(() => setShowSuggestions(false), 150)}
                onChange={(e) => {
                  setSkillForm((p) => ({ ...p, skillName: e.target.value }));
                  setShowSuggestions(true);
                }}
                required
              />
              {showSuggestions && filteredSuggestions.length > 0 && (
                <div className="absolute z-20 mt-1 max-h-48 w-full overflow-y-auto rounded-lg border border-line-strong bg-surface shadow-card">
                  {filteredSuggestions.map((s) => (
                    <button
                      key={s.id}
                      type="button"
                      onMouseDown={(e) => {
                        e.preventDefault();
                        setSkillForm((p) => ({ ...p, skillName: s.name, category: s.category }));
                        setShowSuggestions(false);
                      }}
                      className="flex w-full items-center justify-between px-3 py-2 text-left text-xs transition hover:bg-elevated"
                    >
                      <span className="font-medium text-ink">{s.name}</span>
                      <span className="text-[10px] text-ink-muted">
                        {SKILL_CATEGORY_LABELS[s.category] || s.category}
                      </span>
                    </button>
                  ))}
                </div>
              )}
            </div>

            {trimmedSkillName && !exactCatalogMatch && (
              <div className="space-y-2">
                <div>
                  <label className="ds-label">
                    New custom skill category
                  </label>
                  <select
                    className="ds-input py-2 text-xs"
                    value={skillForm.category}
                    onChange={(e) => setSkillForm((p) => ({ ...p, category: e.target.value }))}
                  >
                    {Object.entries(SKILL_CATEGORY_LABELS).map(([key, label]) => (
                      <option key={key} value={key}>{label}</option>
                    ))}
                    <option value="__CUSTOM__">+ Custom category…</option>
                  </select>
                </div>
                {skillForm.category === '__CUSTOM__' && (
                  <input
                    type="text"
                    className="ds-input py-2 text-xs"
                    placeholder="e.g. Visualization, Analytics, Mobile Dev…"
                    value={skillForm.customCategory}
                    onChange={(e) => setSkillForm((p) => ({ ...p, customCategory: e.target.value }))}
                    required
                  />
                )}
              </div>
            )}

            <div className="grid grid-cols-2 gap-2">
              <div>
                <label className="ds-label">Level</label>
                <select
                  className="ds-input py-2 text-xs"
                  value={skillForm.proficiencyLevel}
                  onChange={(e) => setSkillForm((p) => ({ ...p, proficiencyLevel: e.target.value }))}
                >
                  {PROFICIENCY_LEVELS.map((l) => (
                    <option key={l.value} value={l.value}>{l.label}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="ds-label">Years (opt.)</label>
                <input
                  type="number"
                  step="0.5"
                  min="0"
                  max="50"
                  className="ds-input py-2 text-xs"
                  placeholder="1.0"
                  value={skillForm.yearsUsed}
                  onChange={(e) => setSkillForm((p) => ({ ...p, yearsUsed: e.target.value }))}
                />
              </div>
            </div>
            <button type="submit" disabled={addingSkill || !trimmedSkillName} className="ds-btn-primary w-full py-2 text-xs">
              {addingSkill ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <Plus className="h-3.5 w-3.5" />}
              {trimmedSkillName && !exactCatalogMatch ? `Add "${trimmedSkillName}"` : 'Add / update skill'}
            </button>
          </form>

          <div className="mt-4 flex-1 space-y-2 overflow-y-auto">
            {(profile?.skills || []).length === 0 ? (
              <p className="py-6 text-center text-xs text-ink-muted">No skills added yet.</p>
            ) : (
              profile.skills.map((s) => (
                <div
                  key={s.id}
                  className="flex items-center justify-between gap-2 rounded-lg border border-line bg-canvas/40 px-3 py-2"
                >
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <span className="truncate text-xs font-medium text-ink">{s.name}</span>
                      <StatusBadge variant="accent">{s.proficiencyLevel}</StatusBadge>
                    </div>
                    <div className="mt-0.5 text-[10px] text-ink-muted">
                      {formatCategoryLabel(s.category)} · Self-reported
                      {s.yearsUsed ? ` · ${s.yearsUsed}y` : ''}
                    </div>
                  </div>
                  <button
                    onClick={() => handleRemoveSkill(s.id)}
                    className="rounded p-1 text-ink-muted transition hover:bg-elevated hover:text-rose-500"
                    title="Remove skill"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              ))
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
