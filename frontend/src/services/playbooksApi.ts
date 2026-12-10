import { apiRequest } from './apiClient';
import type { PlaybookDetail, PlaybookSummary } from '@/types/api';

export const playbooksApi = {
  list: (): Promise<PlaybookSummary[]> => apiRequest<PlaybookSummary[]>('/playbooks'),

  get: (playbookId: string): Promise<PlaybookDetail> =>
    apiRequest<PlaybookDetail>(`/playbooks/${encodeURIComponent(playbookId)}`),
};
