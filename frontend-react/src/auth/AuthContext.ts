import { createContext, useContext } from 'react';
import type { CurrentUser, RegisterRequest } from '../api/types';
import type { SystemGrantCode } from '../grants';

export interface AuthContextValue {
    user: CurrentUser | null;
    /** True after the server rejected the token, until the next successful login. */
    sessionExpired: boolean;
    hasGrant: (code: SystemGrantCode) => boolean;
    /** Throws an ApiError if the credentials are wrong. */
    login: (email: string, password: string) => Promise<void>;
    /** Throws an ApiError for a taken email (409) or invalid fields (422). */
    register: (input: RegisterRequest) => Promise<void>;
    logout: () => void;
}

export const AuthContext = createContext<AuthContextValue | null>(null);

/** Gives any component access to the logged-in user and the login/logout functions. */
export function useAuth(): AuthContextValue {
    const value = useContext(AuthContext);
    if (!value) {
        throw new Error('useAuth must be used inside <AuthProvider>');
    }
    return value;
}

/** The logged-in user, for components that only render behind RequireAuth. */
export function useCurrentUser(): CurrentUser {
    const { user } = useAuth();
    if (!user) {
        throw new Error('useCurrentUser must be used behind <RequireAuth>');
    }
    return user;
}
