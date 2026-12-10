import { useQuery } from '@tanstack/react-query';
import { playbooksApi } from '@/services/playbooksApi';

export function usePlaybooks() {
  return useQuery({
    queryKey: ['playbooks'],
    queryFn: () => playbooksApi.list(),
  });
}

export function usePlaybook(playbookId: string | null | undefined) {
  return useQuery({
    queryKey: ['playbooks', playbookId ?? ''],
    queryFn: () => playbooksApi.get(playbookId ?? ''),
    enabled: Boolean(playbookId),
  });
}
