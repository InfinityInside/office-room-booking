import type { Problem } from './types';

/** An error response from the API, with its Problem Details body if there was one. */
export class ApiError extends Error {
    readonly status: number;
    readonly problem: Problem | undefined;

    constructor(status: number, problem: Problem | undefined) {
        super(problem?.detail ?? problem?.title ?? `The request failed (HTTP ${status}).`);
        this.name = 'ApiError';
        this.status = status;
        this.problem = problem;
    }

    /** Field name → message, from a 422's errors list. Empty for other errors. */
    get fieldErrors(): Record<string, string> {
        return Object.fromEntries((this.problem?.errors ?? []).map((e) => [e.field, e.message]));
    }
}

function isProblem(value: unknown): value is Problem {
    return typeof value === 'object' && value !== null && 'status' in value;
}

/** Returns the response's data, or throws an ApiError if the status is an error. */
export function unwrap<T>(result: { data?: T; error?: unknown; response: Response }): T {
    if (!result.response.ok) {
        throw new ApiError(
            result.response.status,
            isProblem(result.error) ? result.error : undefined,
        );
    }
    return result.data as T;
}

/** A message to show for any error: the server's explanation, or a generic one for network failures. */
export function errorMessage(error: unknown): string {
    if (error instanceof ApiError) {
        return error.message;
    }
    return 'Could not reach the server. Check your connection and try again.';
}
