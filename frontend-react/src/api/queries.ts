import { queryOptions } from '@tanstack/react-query';
import { api } from './client';
import { unwrap } from './problems';

/** Every equipment type, sorted by name. Rarely changes. */
export const equipmentTypesQuery = queryOptions({
    queryKey: ['equipment-types'],
    queryFn: async ({ signal }) => unwrap(await api.GET('/equipment-types', { signal })),
    staleTime: 5 * 60_000,
});
