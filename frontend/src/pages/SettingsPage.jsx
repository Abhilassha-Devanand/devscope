import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { KeyRound, Loader2, LogOut, Moon, Sun, UserCog } from 'lucide-react';
import { profileService } from '../services/profileService';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { useToast } from '../context/ToastContext';
import { extractApiError } from '../utils/constants';

export default function SettingsPage() {
  const { user, refreshUser, logout } = useAuth();
  const { theme, setTheme } = useTheme();
  const toast = useToast();
  const navigate = useNavigate();

  const [username, setUsername] = useState(user?.username || '');
  const [savingUser, setSavingUser] = useState(false);

  const [pwd, setPwd] = useState({ currentPassword: '', newPassword: '', confirmPassword: '' });
  const [savingPwd, setSavingPwd] = useState(false);

  const handleUsername = async (e) => {
    e.preventDefault();
    setSavingUser(true);
    try {
      const res = await profileService.updateUsername(username.trim());
      await refreshUser();
      toast.success(res.message);
    } catch (err) {
      toast.error(extractApiError(err, 'Could not update username.'));
    } finally {
      setSavingUser(false);
    }
  };

  const handlePassword = async (e) => {
    e.preventDefault();
    if (pwd.newPassword !== pwd.confirmPassword) {
      toast.error('New passwords do not match.');
      return;
    }
    setSavingPwd(true);
    try {
      const res = await profileService.changePassword(pwd.currentPassword, pwd.newPassword);
      toast.success(res.message);
      setPwd({ currentPassword: '', newPassword: '', confirmPassword: '' });
    } catch (err) {
      toast.error(extractApiError(err, 'Could not change password.'));
    } finally {
      setSavingPwd(false);
    }
  };

  const handleSignOut = async () => {
    await logout();
    toast.info('Signed out of all sessions.');
    navigate('/login');
  };

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-ink">Account Settings</h1>
        <p className="mt-1 text-sm text-ink-secondary">
          Configure appearance, account handle, password, and active sessions.
        </p>
      </div>

      {/* Appearance */}
      <div className="ds-card p-6">
        <h2 className="text-sm font-semibold text-ink">Appearance</h2>
        <p className="mt-0.5 text-xs text-ink-muted">Choose your preferred DevScope workspace theme.</p>
        <div className="mt-4 flex gap-3">
          <button
            type="button"
            onClick={() => setTheme('dark')}
            className={`flex flex-1 items-center justify-center gap-2 rounded-lg border px-4 py-3 text-sm font-medium transition ${
              theme === 'dark'
                ? 'border-accent bg-accent-soft text-accent'
                : 'border-line bg-canvas text-ink-secondary hover:bg-elevated'
            }`}
          >
            <Moon className="h-4 w-4" /> Dark theme
          </button>
          <button
            type="button"
            onClick={() => setTheme('light')}
            className={`flex flex-1 items-center justify-center gap-2 rounded-lg border px-4 py-3 text-sm font-medium transition ${
              theme === 'light'
                ? 'border-accent bg-accent-soft text-accent'
                : 'border-line bg-canvas text-ink-secondary hover:bg-elevated'
            }`}
          >
            <Sun className="h-4 w-4" /> Light theme
          </button>
        </div>
      </div>

      {/* Username */}
      <form onSubmit={handleUsername} className="ds-card space-y-4 p-6">
        <div className="flex items-center gap-2">
          <UserCog className="h-4 w-4 text-accent" />
          <h2 className="text-sm font-semibold text-ink">Username</h2>
        </div>
        <div className="flex flex-col gap-3 sm:flex-row">
          <input
            className="ds-input font-mono text-sm"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            required
          />
          <button type="submit" disabled={savingUser} className="ds-btn-primary shrink-0">
            {savingUser && <Loader2 className="h-4 w-4 animate-spin" />}
            Update username
          </button>
        </div>
      </form>

      {/* Password */}
      <form onSubmit={handlePassword} className="ds-card space-y-4 p-6">
        <div className="flex items-center gap-2">
          <KeyRound className="h-4 w-4 text-accent" />
          <h2 className="text-sm font-semibold text-ink">Change Password</h2>
        </div>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
          <div>
            <label className="ds-label">Current password</label>
            <input
              type="password"
              className="ds-input"
              value={pwd.currentPassword}
              onChange={(e) => setPwd((p) => ({ ...p, currentPassword: e.target.value }))}
              required
            />
          </div>
          <div>
            <label className="ds-label">New password</label>
            <input
              type="password"
              className="ds-input"
              minLength={8}
              value={pwd.newPassword}
              onChange={(e) => setPwd((p) => ({ ...p, newPassword: e.target.value }))}
              required
            />
          </div>
          <div>
            <label className="ds-label">Confirm new password</label>
            <input
              type="password"
              className="ds-input"
              minLength={8}
              value={pwd.confirmPassword}
              onChange={(e) => setPwd((p) => ({ ...p, confirmPassword: e.target.value }))}
              required
            />
          </div>
        </div>
        <div className="flex justify-end">
          <button type="submit" disabled={savingPwd} className="ds-btn-primary">
            {savingPwd && <Loader2 className="h-4 w-4 animate-spin" />}
            Update password
          </button>
        </div>
      </form>

      {/* Sign out */}
      <div className="ds-card flex flex-col items-start justify-between gap-4 border-rose-500/20 p-6 sm:flex-row sm:items-center">
        <div>
          <h2 className="text-sm font-semibold text-ink">Session Security</h2>
          <p className="mt-0.5 text-xs text-ink-muted">
            Revoke all refresh tokens stored for your account and sign out.
          </p>
        </div>
        <button onClick={handleSignOut} className="ds-btn-secondary border-rose-500/30 text-rose-500 hover:bg-rose-500/10">
          <LogOut className="h-4 w-4" />
          Sign out all sessions
        </button>
      </div>
    </div>
  );
}
