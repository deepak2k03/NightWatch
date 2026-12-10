import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { auditApi } from '@/services/auditApi';
import { settingsApi } from '@/services/settingsApi';

export function useAuditLogs(date: string, limit = 50, enabled = true) {
  return useQuery({
    queryKey: ['audit-logs', date, limit],
    queryFn: () => auditApi.list(date, limit),
    enabled,
  });
}

export function useNotificationSettings(enabled = true) {
  return useQuery({
    queryKey: ['settings', 'notifications'],
    queryFn: () => settingsApi.getNotifications(),
    enabled,
  });
}

export function useUpdateNotificationSettings() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (channels: string[]) => settingsApi.updateNotifications(channels),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['settings', 'notifications'] });
    },
  });
}
