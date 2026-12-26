import { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { Check, Loader2 } from 'lucide-react';
import BrandLogo from '../components/common/BrandLogo';
import ThemeToggle from '../components/common/ThemeToggle';
import { authService } from '../services/authService';
import { useToast } from '../context/ToastContext';
import { extractApiError } from '../utils/constants';

export default function ResetPasswordPage() {
  const [params] = useSearchParams();
  const [token, setToken] = useState(params.get('token') || '');
  const [newPassword, setNewPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const navigate = useNavigate();
  const toast = useToast();

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const res = await authService.resetPassword(token.trim(), newPassword);
      toast.success(res.message);
      navigate('/login');
    } catch (err) {
      setError(extractApiError(err, 'Could not reset password.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex min-h-screen flex-col bg-canvas text-ink">
      <header className="flex h-16 items-center justify-between px-6">
        <Link to="/"><BrandLogo /></Link>
        <ThemeToggle />
      </header>
      <div className="flex flex-1 items-center justify-center px-4 py-12">
        <div className="ds-card w-full max-w-md p-8">
          <h1 className="text-xl font-semibold tracking-tight text-ink">Set a new password</h1>
          <p className="mt-1.5 text-sm text-ink-secondary">
            Paste your one-time reset token and choose a strong password.
          </p>

          {error && (
            <div className="mt-4 rounded-lg border border-rose-500/30 bg-rose-500/10 px-3.5 py-2.5 text-xs text-rose-500">
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} className="mt-5 space-y-4">
            <div>
              <label htmlFor="token" className="ds-label">Reset token</label>
              <input
                id="token"
                type="text"
                className="ds-input font-mono text-xs"
                value={token}
                onChange={(e) => setToken(e.target.value)}
                required
              />
            </div>
            <div>
              <label htmlFor="newPassword" className="ds-label">New password</label>
              <input
                id="newPassword"
                type="password"
                className="ds-input"
                placeholder="At least 8 characters"
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                required
                minLength={8}
              />
            </div>
            <button type="submit" disabled={submitting} className="ds-btn-primary w-full">
              {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <Check className="h-4 w-4" />}
              Update password
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
