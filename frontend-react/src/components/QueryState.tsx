import type { ReactNode } from 'react';
import type { UseQueryResult } from '@tanstack/react-query';
import { errorMessage } from '../api/problems';
import { Alert } from './ui/Alert';
import { Button } from './ui/Button';

interface QueryStateProps<T> {
    query: UseQueryResult<T>;
    loading?: ReactNode;
    children: (data: T) => ReactNode;
}

/** Renders a query's loading and error states the same way everywhere, and its data otherwise. */
export function QueryState<T>({ query, loading, children }: QueryStateProps<T>) {
    if (query.isPending) {
        return loading ?? <p className="text-sm text-muted">Loading…</p>;
    }
    if (query.isError) {
        return (
            <Alert tone="error" className="flex items-center justify-between gap-3">
                <span>{errorMessage(query.error)}</span>
                <Button size="sm" onClick={() => query.refetch()}>
                    Try again
                </Button>
            </Alert>
        );
    }
    return children(query.data);
}
