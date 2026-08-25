import { useQuery } from '@tanstack/react-query';
import { fetchTasks } from './tasks';

export function useTasks() {
  return useQuery({ queryKey: ['tasks'], queryFn: fetchTasks });
}
