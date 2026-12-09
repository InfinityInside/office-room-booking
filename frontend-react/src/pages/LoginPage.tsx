import { useAuth } from '../auth/AuthContext.ts';
import { Link, Navigate, useLocation, useNavigate } from 'react-router';
import { useState, type SubmitEvent } from 'react';
import { Field } from '../components/ui/Field.tsx';
import { Input } from '../components/ui/Input.tsx';
import { Button } from '../components/ui/Button.tsx';
import { Card } from '../components/ui/Card.tsx';
import { Alert } from '../components/ui/Alert.tsx';
import { errorMessage } from '../api/problems.ts';

export function LoginPage() {
    const { login, user, sessionExpired } = useAuth();
    const navigate = useNavigate();
    const location = useLocation();
    const from = (location.state as { from?: string } | null)?.from ?? '/';

    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');
    const [error, setError] = useState<string | null>(null);
    const [submitting, setSubmitting] = useState(false);

    if (user) {
        return <Navigate to={from} replace />;
    }

    async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
        event.preventDefault();
        setError(null);
        setSubmitting(true);
        try {
            await login(email, password);
            navigate(from, { replace: true });
        } catch (e) {
            setError(errorMessage(e));
        } finally {
            setSubmitting(false);
        }
    }

    return (
        <main className="flex min-h-screen items-center justify-center p-6">
            <div className="flex w-full max-w-sm flex-col gap-6">
                <h1 className="text-3xl font-semibold tracking-tight">Log in</h1>

                <Card>
                    <form onSubmit={handleSubmit} className="flex flex-col gap-4">
                        {sessionExpired && (
                            <Alert tone="warning">
                                Your session has expired. Please log in again.
                            </Alert>
                        )}
                        <Field label="Email">
                            <Input
                                type="email"
                                value={email}
                                onChange={(e) => setEmail(e.target.value)}
                                autoComplete="email"
                                required
                            />
                        </Field>
                        <Field label="Password">
                            <Input
                                type="password"
                                value={password}
                                onChange={(e) => setPassword(e.target.value)}
                                autoComplete="current-password"
                                required
                            />
                        </Field>

                        {error && <Alert tone="error">{error}</Alert>}

                        <Button
                            type="submit"
                            variant="primary"
                            className="w-full"
                            disabled={submitting}
                        >
                            {submitting ? 'Logging in…' : 'Log in'}
                        </Button>
                    </form>
                </Card>

                <p className="text-sm text-muted">
                    No account yet?{' '}
                    <Link to="/register" className="font-medium text-brand hover:text-brand-hover">
                        Register
                    </Link>
                </p>
                {(import.meta.env.DEV || import.meta.env.VITE_SHOW_DEMO_ACCOUNTS === 'true') && (
                    <p className="rounded-lg border border-border px-3 py-2 text-xs text-muted">
                        Demo accounts (password <code>demo-password</code>): anna@office.test
                        (admin), tom@office.test, ivy@office.test (IT grant)
                    </p>
                )}
            </div>
        </main>
    );
}
