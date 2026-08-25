import type { RunResult } from '../api/runTask';

export function formatRunResultAsText(result: RunResult): string {
  const lines = [`Run ID: ${result.runId}`, `狀態: ${result.status}`, ''];
  for (const step of result.steps) {
    lines.push(`- ${step.stepId}: ${step.status}（影響 ${step.affectedRows} 列）`);
    if (step.errorMessage) {
      lines.push(`  錯誤: ${step.errorMessage}`);
    }
  }
  return lines.join('\n');
}
