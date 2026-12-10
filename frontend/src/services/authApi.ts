import { apiRequest } from './apiClient';
import type { AuthTokenResponse, LoginRequest, UserSummary } from '@/types/api';

export const authApi = {
  login: (payload: LoginRequest): Promise<AuthTokenResponse> =>
    apiRequest<AuthTokenResponse>('/auth/login', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  me: (): Promise<UserSummary> => apiRequest<UserSummary>('/auth/me'),
};
