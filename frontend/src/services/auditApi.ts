import { apiRequest } from './apiClient';
import type { AuditLogDto } from '@/types/api';

export const auditApi = {
  list: (date?: string, limit = 50): Promise<AuditLogDto[]> => {
    const params = new URLSearchParams();
    if (date) params.set('date', date);
    params.set('limit', String(limit));
    return apiRequest<AuditLogDto[]>(`/audit-logs?${params.toString()}`);
  },
};
