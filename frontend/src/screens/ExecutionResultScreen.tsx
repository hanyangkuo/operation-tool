import { useState } from 'react';
import type { RunResult } from '../api/runTask';
import { formatRunResultAsText } from '../formatting/runResult';

interface Props {
  result: RunResult;
  onBackToList: () => void;
}

const STEP_STATUS_LABEL: Record<string, string> = {
  COMMITTED: '已生效',
  ROLLED_BACK: '已回復',
  FAILED: '失敗',
  NOT_RUN: '未執行',
};

export default function ExecutionResultScreen({ result, onBackToList }: Props) {
  const [copied, setCopied] = useState(false);

  return (
    <div>
      <h2>執行結果</h2>
      <p>Run ID: {result.runId}</p>
      <p>整體狀態：{result.status}</p>
      <ul>
        {result.steps.map((step) => (
          <li key={step.stepId} style={{ marginBottom: '0.5rem' }}>
            <strong>{step.stepId}</strong>：{STEP_STATUS_LABEL[step.status] ?? step.status}
            {step.status !== 'NOT_RUN' && <span>（影響 {step.affectedRows} 列）</span>}
            {step.errorMessage && <p style={{ color: 'crimson', margin: 0 }}>{step.errorMessage}</p>}
          </li>
        ))}
      </ul>
      <button
        onClick={() => {
          void navigator.clipboard.writeText(formatRunResultAsText(result)).then(() => setCopied(true));
        }}
      >
        {copied ? '已複製' : '複製為文字'}
      </button>{' '}
      <button onClick={onBackToList}>返回清單</button>
    </div>
  );
}
