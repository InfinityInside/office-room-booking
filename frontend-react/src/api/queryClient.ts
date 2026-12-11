import { QueryClient } from '@tanstack/react-query';
import { ApiError } from './problems';

/** The app's one cache for server data. */
export const queryClient = new QueryClient({
    defaultOptions: {
        queries: {
            // Data counts as fresh for 30 seconds: used without a request, then refetched in the background.
            staleTime: 30_000,
            // Retry network failures and server errors twice; a 4xx won't succeed by repeating it.
            retry: (failureCount, error) => {
                if (error instanceof ApiError && error.status < 500) {
                    return false;
                }
                return failureCount < 2;
            },
        },
    },
});
