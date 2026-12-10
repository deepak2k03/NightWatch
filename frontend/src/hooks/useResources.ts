import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { resourcesApi } from '@/services/resourcesApi';
import type { AssignOwnerRequest, UpsertResourceRequest } from '@/types/api';
import { getPollIntervalMs } from '@/utils/format';

export const resourceKeys = {
  all: ['resources'] as const,
  detail: (resourceId: string) => ['resources', resourceId] as const,
};

export function useResources() {
  return useQuery({
    queryKey: resourceKeys.all,
    queryFn: () => resourcesApi.list(),
    refetchInterval: getPollIntervalMs() * 2,
  });
}

export function useUpsertResource() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: UpsertResourceRequest) => resourcesApi.upsert(payload),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: resourceKeys.all });
    },
  });
}

export function useAssignResourceOwner() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ resourceId, payload }: { resourceId: string; payload: AssignOwnerRequest }) =>
      resourcesApi.assignOwner(resourceId, payload),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: resourceKeys.all });
    },
  });
}

export function useRemoveResourceOwner() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ resourceId, userId }: { resourceId: string; userId: string }) =>
      resourcesApi.removeOwner(resourceId, userId),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: resourceKeys.all });
    },
  });
}
