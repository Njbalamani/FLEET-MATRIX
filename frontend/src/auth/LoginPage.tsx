import { useState, type FormEvent } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { ArrowRight, LockKeyhole, Mail, ShieldCheck } from 'lucide-react';
import { useAuth } from './AuthContext';

interface LoginLocationState {
  from?: { pathname?: string };
}

export function LoginPage() {
  const { login, isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const destination = (location.state as LoginLocationState | null)?.from?.pathname ?? '/';

  async function handleSubmit(event: FormEvent<HTMLFormElement>): Promise<void> {
    event.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await login(email.trim(), password);
      navigate(destination, { replace: true });
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to sign in');
    } finally {
      setSubmitting(false);
    }
  }

  if (isAuthenticated) {
    return <Navigate to={destination} replace />;
  }

  return (
    <main className="login-page">
      <div className="login-glow login-glow-one" />
      <div className="login-glow login-glow-two" />
      <section className="login-panel">
        <div className="login-brand">
          <div className="brand-mark">
            <ShieldCheck size={22} />
          </div>
          <div>
            <span className="brand-name">FleetMatrix</span>
            <span className="brand-caption">Control Tower</span>
          </div>
        </div>

        <div className="login-copy">
          <p className="eyebrow">Operations command center</p>
          <h1>Sign in to your fleet workspace</h1>
          <p>
            Monitor vehicles, shipments, warehouse handovers, and financial performance from one operational
            view.
          </p>
        </div>

        <form className="login-form" onSubmit={(event) => void handleSubmit(event)}>
          <label className="field-label" htmlFor="email">
            Work email
          </label>
          <div className="input-with-icon">
            <Mail size={17} />
            <input
              id="email"
              type="email"
              autoComplete="username"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              placeholder="you@company.com"
              required
            />
          </div>

          <label className="field-label" htmlFor="password">
            Password
          </label>
          <div className="input-with-icon">
            <LockKeyhole size={17} />
            <input
              id="password"
              type="password"
              autoComplete="current-password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              placeholder="Enter your password"
              required
            />
          </div>

          {error ? <div className="form-error" role="alert">{error}</div> : null}

          <button className="primary-button login-button" type="submit" disabled={submitting}>
            {submitting ? 'Signing in…' : 'Sign in'}
            <ArrowRight size={18} />
          </button>
        </form>

        <p className="login-footnote">Access is scoped to your tenant and role permissions.</p>
      </section>
    </main>
  );
}
