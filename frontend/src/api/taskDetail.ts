export interface ParameterView {
  name: string;
  label: string;
  required: boolean;
  pattern: string | null;
  description: string;
}

export interface StepView {
  id: string;
  target: string;
  sql: string;
}

export interface TaskDetail {
  id: string;
  name: string;
  description: string;
  category: string;
  parameters: ParameterView[];
  steps: StepView[];
}

export async function fetchTaskDetail(taskId: string): Promise<TaskDetail> {
  const response = await fetch(`/api/tasks/${encodeURIComponent(taskId)}`);
  if (!response.ok) {
    throw new Error(`Unexpected response from /api/tasks/${taskId}: ${response.status}`);
  }
  return (await response.json()) as TaskDetail;
}
