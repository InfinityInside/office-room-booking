import { useEffect, useState, type ReactNode } from 'react';
import { api, onSessionExpired } from '../api/client';
import { unwrap } from '../api/problems';
import { tokenStorage } from '../api/tokenStorage';
import type { AuthResponse, CurrentUser, RegisterRequest } from '../api/types';
import type { SystemGrantCode } from '../grants';
import { AuthContext } from './AuthContext';
import { useQueryClient } from '@tanstack/react-query';

interface AuthProviderProps {
    children: ReactNode;
}

export function AuthProvider({ children }: AuthProviderProps) {
    const queryClient = useQueryClient();
    const [user, setUser] = useState<CurrentUser | null>(null);
    // With a stored token, we don't know who the user is until /auth/me answers.
    const [restoring, setRestoring] = useState(() => tokenStorage.get() !== null);
    const [sessionExpired, setSessionExpired] = useState(false);

    // After a reload, the token is still in localStorage, but the user object isn't: ask the server.
    useEffect(() => {
        if (!restoring) {
            return;
        }
        let ignore = false;
        api.GET('/auth/me')
            .then(({ data }) => {
                if (!ignore) {
                    setUser(data ?? null);
                }
            })
            .catch(() => {
                // Server unreachable: start logged out; the token stays for the next try.
            })
            .finally(() => {
                if (!ignore) {
                    setRestoring(false);
                }
            });
        return () => {
            ignore = true;
        };
    }, [restoring]);

    // When the API client sees our token rejected, forget the user.
    useEffect(
        () =>
            onSessionExpired(() => {
                queryClient.clear();
                setUser(null);
                setSessionExpired(true);
            }),
        [queryClient],
    );

    function startSession(response: AuthResponse) {
        tokenStorage.set(response.accessToken);
        setUser(response.user);
        setSessionExpired(false);
    }

    async function login(email: string, password: string): Promise<void> {
        startSession(unwrap(await api.POST('/auth/login', { body: { email, password } })));
    }

    async function register(input: RegisterRequest): Promise<void> {
        startSession(unwrap(await api.POST('/auth/register', { body: input })));
    }

    function logout() {
        tokenStorage.clear();
        queryClient.clear();
        setUser(null);
    }

    function hasGrant(code: SystemGrantCode): boolean {
        return user?.grantCodes.includes(code) ?? false;
    }

    if (restoring) {
        return <p className="p-6 text-sm text-muted">Loading…</p>;
    }

    const value = { user, sessionExpired, hasGrant, login, register, logout };

    return <AuthContext value={value}>{children}</AuthContext>;
}
