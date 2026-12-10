import { apiRequest } from './apiClient';
import type { CreateUserRequest, UserSummary } from '@/types/api';

export const usersApi = {
  list: (): Promise<UserSummary[]> => apiRequest<UserSummary[]>('/users'),

  create: (payload: CreateUserRequest): Promise<UserSummary> =>
    apiRequest<UserSummary>('/users', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  updateStatus: (userId: string, active: boolean): Promise<UserSummary> =>
    apiRequest<UserSummary>(`/users/${encodeURIComponent(userId)}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ active }),
    }),
};
