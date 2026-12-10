import { apiRequest } from './apiClient';
import type { AssignOwnerRequest, ResourceView, UpsertResourceRequest } from '@/types/api';

export const resourcesApi = {
  list: (): Promise<ResourceView[]> => apiRequest<ResourceView[]>('/resources'),

  get: (resourceId: string): Promise<ResourceView> =>
    apiRequest<ResourceView>(`/resources/${encodeURIComponent(resourceId)}`),

  upsert: (payload: UpsertResourceRequest): Promise<ResourceView> =>
    apiRequest<ResourceView>('/resources', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  assignOwner: (resourceId: string, payload: AssignOwnerRequest): Promise<ResourceView> =>
    apiRequest<ResourceView>(`/resources/${encodeURIComponent(resourceId)}/owners`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  removeOwner: (resourceId: string, userId: string): Promise<ResourceView> =>
    apiRequest<ResourceView>(
      `/resources/${encodeURIComponent(resourceId)}/owners/${encodeURIComponent(userId)}`,
      { method: 'DELETE' },
    ),
};
