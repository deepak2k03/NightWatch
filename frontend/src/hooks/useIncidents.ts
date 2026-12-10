import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { incidentsApi } from '@/services/incidentsApi';
import type { IncidentFilterParams } from '@/types/api';
import { getPollIntervalMs } from '@/utils/format';

export const incidentKeys = {
  all: ['incidents'] as const,
  summary: ['incidents', 'summary'] as const,
  list: (filters: IncidentFilterParams) => ['incidents', 'list', filters] as const,
  detail: (incidentId: string) => ['incidents', 'detail', incidentId] as const,
};

export function useIncidentSummary() {
  return useQuery({
    queryKey: incidentKeys.summary,
    queryFn: () => incidentsApi.summary(),
    refetchInterval: getPollIntervalMs(),
  });
}

export function useIncidents(filters: IncidentFilterParams) {
  return useQuery({
    queryKey: incidentKeys.list(filters),
    queryFn: () => incidentsApi.list(filters),
    refetchInterval: getPollIntervalMs(),
  });
}

export function useIncidentDetail(incidentId: string | undefined) {
  return useQuery({
    queryKey: incidentKeys.detail(incidentId ?? ''),
    queryFn: () => incidentsApi.detail(incidentId ?? ''),
    enabled: Boolean(incidentId),
    refetchInterval: getPollIntervalMs(),
  });
}

export function useAcknowledgeIncident(incidentId: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (note?: string) => incidentsApi.acknowledge(incidentId, note),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: incidentKeys.detail(incidentId) });
      void qc.invalidateQueries({ queryKey: incidentKeys.all });
    },
  });
}

export function useResolveIncident(incidentId: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (resolutionSummary: string) => incidentsApi.resolve(incidentId, resolutionSummary),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: incidentKeys.detail(incidentId) });
      void qc.invalidateQueries({ queryKey: incidentKeys.all });
    },
  });
}
