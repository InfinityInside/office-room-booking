const KEY = 'roomBooking.accessToken';

/**
 * Keeps the access token across page reloads. localStorage can throw
 * (private mode, storage disabled), so every access is guarded.
 */
export const tokenStorage = {
    get(): string | null {
        try {
            return localStorage.getItem(KEY);
        } catch {
            return null;
        }
    },
    set(token: string): void {
        try {
            localStorage.setItem(KEY, token);
        } catch {
            // Storage unavailable: the session lasts until the page is reloaded.
        }
    },
    clear(): void {
        try {
            localStorage.removeItem(KEY);
        } catch {
            // Nothing to clear.
        }
    },
};
