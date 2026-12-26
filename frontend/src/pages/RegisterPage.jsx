import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Loader2, UserPlus } from 'lucide-react';
import BrandLogo from '../components/common/BrandLogo';
import ThemeToggle from '../components/common/ThemeToggle';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { TARGET_ROLES, extractApiError } from '../utils/constants';

export default function RegisterPage() {
  const [form, setForm] = useState({
    fullName: '',
    username: '',
    email: '',
    password: '',
    targetRole: 'Software Engineer',
  });
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});

  const { register } = useAuth();
  const navigate = useNavigate();
  const toast = useToast();

  const update = (key, value) => setForm((prev) => ({ ...prev, [key]: value }));

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setFieldErrors({});
    if (form.password.length < 8) {
      setFieldErrors({ password: 'Password must be at least 8 characters long.' });
      return;
    }

    setSubmitting(true);
    try {
      await register(form);
      toast.success('Account created! Welcome to DevScope.');
      navigate('/dashboard', { replace: true });
    } catch (err) {
      const apiFields = err?.response?.data?.fieldErrors;
      if (apiFields) setFieldErrors(apiFields);
      setError(extractApiError(err, 'Could not create your account.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex min-h-screen flex-col bg-canvas text-ink">
      <header className="flex h-16 items-center justify-between px-6">
        <Link to="/">
          <BrandLogo />
        </Link>
        <ThemeToggle />
      </header>

      <div className="flex flex-1 items-center justify-center px-4 py-10">
        <div className="ds-card w-full max-w-md p-8">
          <div className="mb-6">
            <h1 className="text-xl font-semibold tracking-tight text-ink">Create your account</h1>
            <p className="mt-1.5 text-sm text-ink-secondary">
              Set up your developer profile and start tracking real skills.
            </p>
          </div>

          {error && (
            <div className="mb-5 rounded-lg border border-rose-500/30 bg-rose-500/10 px-3.5 py-2.5 text-xs text-rose-500 dark:text-rose-400">
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-4">
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="fullName" className="ds-label">Full name</label>
                <input
                  id="fullName"
                  type="text"
                  className="ds-input"
                  placeholder="Aarav Sharma"
                  value={form.fullName}
                  onChange={(e) => update('fullName', e.target.value)}
                />
              </div>
              <div>
                <label htmlFor="username" className="ds-label">Username</label>
                <input
                  id="username"
                  type="text"
                  className="ds-input"
                  placeholder="aarav.dev"
                  value={form.username}
                  onChange={(e) => update('username', e.target.value)}
                  required
                />
                {fieldErrors.username && (
                  <p className="mt-1 text-[11px] text-rose-500">{fieldErrors.username}</p>
                )}
              </div>
            </div>

            <div>
              <label htmlFor="email" className="ds-label">Email address</label>
              <input
                id="email"
                type="email"
                autoComplete="email"
                className="ds-input"
                placeholder="aarav@example.com"
                value={form.email}
                onChange={(e) => update('email', e.target.value)}
                required
              />
              {fieldErrors.email && (
                <p className="mt-1 text-[11px] text-rose-500">{fieldErrors.email}</p>
              )}
            </div>

            <div>
              <label htmlFor="targetRole" className="ds-label">Target developer role</label>
              <select
                id="targetRole"
                className="ds-input"
                value={form.targetRole}
                onChange={(e) => update('targetRole', e.target.value)}
              >
                {TARGET_ROLES.map((role) => (
                  <option key={role} value={role}>
                    {role}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label htmlFor="password" className="ds-label">Password</label>
              <input
                id="password"
                type="password"
                autoComplete="new-password"
                className="ds-input"
                placeholder="At least 8 characters"
                value={form.password}
                onChange={(e) => update('password', e.target.value)}
                required
              />
              {fieldErrors.password && (
                <p className="mt-1 text-[11px] text-rose-500">{fieldErrors.password}</p>
              )}
            </div>

            <button type="submit" disabled={submitting} className="ds-btn-primary mt-2 w-full">
              {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <UserPlus className="h-4 w-4" />}
              {submitting ? 'Creating account…' : 'Create account'}
            </button>
          </form>

          <p className="mt-6 text-center text-xs text-ink-muted">
            Already have an account?{' '}
            <Link to="/login" className="font-medium text-accent hover:underline">
              Sign in
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
}
