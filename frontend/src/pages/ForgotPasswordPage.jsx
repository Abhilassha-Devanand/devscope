import { useState } from 'react';
import { Link } from 'react-router-dom';
import { KeyRound, Loader2 } from 'lucide-react';
import BrandLogo from '../components/common/BrandLogo';
import ThemeToggle from '../components/common/ThemeToggle';
import { authService } from '../services/authService';
import { extractApiError } from '../utils/constants';

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [message, setMessage] = useState('');
  const [devToken, setDevToken] = useState('');
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    setDevToken('');
    setSubmitting(true);
    try {
      const res = await authService.forgotPassword(email.trim());
      setMessage(res.message);
      if (res.devResetToken) {
        setDevToken(res.devResetToken);
      }
    } catch (err) {
      setError(extractApiError(err));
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
          <h1 className="text-xl font-semibold tracking-tight text-ink">Reset your password</h1>
          <p className="mt-1.5 text-sm text-ink-secondary">
            Enter your account email to generate a one-time reset token.
          </p>

          {error && (
            <div className="mt-4 rounded-lg border border-rose-500/30 bg-rose-500/10 px-3.5 py-2.5 text-xs text-rose-500">
              {error}
            </div>
          )}

          {message && (
            <div className="mt-4 rounded-lg border border-emerald-500/30 bg-emerald-500/10 px-3.5 py-3 text-xs text-emerald-600 dark:text-emerald-400">
              <p>{message}</p>
              {devToken && (
                <div className="mt-2 border-t border-emerald-500/20 pt-2">
                  <p className="font-semibold">Local dev mode token:</p>
                  <code className="mt-1 block break-all rounded bg-canvas/60 p-2 font-mono text-[11px]">
                    {devToken}
                  </code>
                  <Link
                    to={`/reset-password?token=${encodeURIComponent(devToken)}`}
                    className="mt-2 inline-block font-medium text-accent hover:underline"
                  >
                    Continue to reset password →
                  </Link>
                </div>
              )}
            </div>
          )}

          <form onSubmit={handleSubmit} className="mt-5 space-y-4">
            <div>
              <label htmlFor="email" className="ds-label">Email address</label>
              <input
                id="email"
                type="email"
                className="ds-input"
                placeholder="you@example.com"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />
            </div>
            <button type="submit" disabled={submitting} className="ds-btn-primary w-full">
              {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <KeyRound className="h-4 w-4" />}
              Send reset token
            </button>
          </form>

          <p className="mt-6 text-center text-xs text-ink-muted">
            Remembered it?{' '}
            <Link to="/login" className="font-medium text-accent hover:underline">Back to sign in</Link>
          </p>
        </div>
      </div>
    </div>
  );
}
