import { apiRequest } from './apiClient';
import type {
  IncidentDetailResponse,
  IncidentFilterParams,
  IncidentRecord,
  IncidentSummaryItem,
  IncidentSummaryResponse,
  PageResponse,
} from '@/types/api';

export const incidentsApi = {
  list: (filters: IncidentFilterParams = {}): Promise<PageResponse<IncidentSummaryItem>> => {
    const params = new URLSearchParams();
    if (filters.status) params.set('status', filters.status);
    if (filters.severity) params.set('severity', filters.severity);
    if (filters.resourceId) params.set('resourceId', filters.resourceId);
    if (filters.assignedTo) params.set('assignedTo', filters.assignedTo);
    if (filters.search) params.set('search', filters.search);
    params.set('page', String(filters.page ?? 0));
    params.set('size', String(filters.size ?? 20));
    return apiRequest<PageResponse<IncidentSummaryItem>>(`/incidents?${params.toString()}`);
  },

  summary: (): Promise<IncidentSummaryResponse> =>
    apiRequest<IncidentSummaryResponse>('/incidents/summary'),

  detail: (incidentId: string): Promise<IncidentDetailResponse> =>
    apiRequest<IncidentDetailResponse>(`/incidents/${encodeURIComponent(incidentId)}`),

  acknowledge: (incidentId: string, note?: string): Promise<IncidentRecord> =>
    apiRequest<IncidentRecord>(`/incidents/${encodeURIComponent(incidentId)}/acknowledge`, {
      method: 'POST',
      body: JSON.stringify({ note: note ?? '' }),
    }),

  resolve: (incidentId: string, resolutionSummary: string): Promise<IncidentRecord> =>
    apiRequest<IncidentRecord>(`/incidents/${encodeURIComponent(incidentId)}/resolve`, {
      method: 'POST',
      body: JSON.stringify({ resolutionSummary }),
    }),
};
