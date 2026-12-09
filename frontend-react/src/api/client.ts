import createClient, { type Middleware } from 'openapi-fetch';
import type { paths } from './schema';
import { tokenStorage } from './tokenStorage';

/**
 * The typed API client. Every path, parameter, request body and response
 * is checked against the contract at compile time.
 */
export const api = createClient<paths>({ baseUrl: '/api' });

type Listener = () => void;

const sessionExpiredListeners = new Set<Listener>();

/** Calls the listener whenever the server rejects our token. Returns a function that unsubscribes. */
export function onSessionExpired(listener: Listener): () => void {
    sessionExpiredListeners.add(listener);
    return () => {
        sessionExpiredListeners.delete(listener);
    };
}

/** Adds the token to every request, and drops it when the server rejects it. */
const authentication: Middleware = {
    onRequest({ request }) {
        const token = tokenStorage.get();
        if (token) {
            request.headers.set('Authorization', `Bearer ${token}`);
        }
        return request;
    },
    onResponse({ request, response }) {
        // Only a request that carried a token can mean "your session is over".
        // A 401 from the login form (wrong password) has no token, and is handled by the form.
        if (response.status === 401 && request.headers.has('Authorization')) {
            tokenStorage.clear();
            sessionExpiredListeners.forEach((listener) => listener());
        }
        return response;
    },
};

api.use(authentication);
