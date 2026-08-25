import { useQuery } from '@tanstack/react-query';
import { fetchTaskDetail } from './taskDetail';

export function useTaskDetail(taskId: string) {
  return useQuery({ queryKey: ['task', taskId], queryFn: () => fetchTaskDetail(taskId) });
}
