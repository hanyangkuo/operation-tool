export type StepStatus = 'COMMITTED' | 'ROLLED_BACK' | 'FAILED' | 'NOT_RUN';
export type RunStatus = 'SUCCESS' | 'PARTIAL' | 'FAILED';

export interface StepResult {
  stepId: string;
  status: StepStatus;
  affectedRows: number;
  errorMessage: string | null;
}

export interface RunResult {
  runId: string;
  status: RunStatus;
  steps: StepResult[];
}

function readCookie(name: string): string | null {
  const match = document.cookie.match(new RegExp('(?:^|; )' + name + '=([^;]*)'));
  return match ? decodeURIComponent(match[1]) : null;
}

export async function runTask(taskId: string, parameters: Record<string, string>): Promise<RunResult> {
  // CSRF 保護是開著的（cookie session，不是 token-based API）：
  // Spring Security 把 token 放進一支 JS 讀得到的 cookie，這裡讀出來
  // 塞進 header 帶回去，是官方文件給 SPA 場景的標準做法。
  const csrfToken = readCookie('XSRF-TOKEN');

  const response = await fetch(`/api/tasks/${encodeURIComponent(taskId)}/run`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(csrfToken ? { 'X-XSRF-TOKEN': csrfToken } : {}),
    },
    body: JSON.stringify({ parameters }),
  });

  if (!response.ok) {
    throw new Error(`Unexpected response from run: ${response.status}`);
  }
  return (await response.json()) as RunResult;
}
