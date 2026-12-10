import { apiRequest } from './apiClient';
import type { ChannelStatusView } from '@/types/api';

export const settingsApi = {
  getNotifications: (): Promise<ChannelStatusView[]> =>
    apiRequest<ChannelStatusView[]>('/settings/notifications'),

  updateNotifications: (channels: string[]): Promise<ChannelStatusView[]> =>
    apiRequest<ChannelStatusView[]>('/settings/notifications', {
      method: 'PUT',
      body: JSON.stringify({ channels }),
    }),
};
