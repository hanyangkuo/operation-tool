export interface TaskSummary {
  id: string;
  name: string;
  description: string;
  category: string;
  available: boolean;
}

export async function fetchTasks(): Promise<TaskSummary[]> {
  const response = await fetch('/api/tasks');
  if (!response.ok) {
    throw new Error(`Unexpected response from /api/tasks: ${response.status}`);
  }
  return (await response.json()) as TaskSummary[];
}
