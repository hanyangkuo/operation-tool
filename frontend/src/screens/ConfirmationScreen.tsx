import { useState } from 'react';
import { useTaskDetail } from '../api/useTaskDetail';
import { runTask, type RunResult } from '../api/runTask';

interface Props {
  taskId: string;
  values: Record<string, string>;
  onBack: () => void;
  onExecuted: (result: RunResult) => void;
}

export default function ConfirmationScreen({ taskId, values, onBack, onExecuted }: Props) {
  const { data: task, isLoading, isError } = useTaskDetail(taskId);
  const [executing, setExecuting] = useState(false);
  const [executeError, setExecuteError] = useState<string | null>(null);

  if (isLoading) {
    return <p>載入中…</p>;
  }
  if (isError || !task) {
    return <p>Task 載入失敗，請重新整理頁面。</p>;
  }

  async function handleExecute() {
    setExecuting(true);
    setExecuteError(null);
    try {
      const result = await runTask(taskId, values);
      onExecuted(result);
    } catch {
      setExecuteError('執行失敗，請確認網路連線後再試一次。');
    } finally {
      setExecuting(false);
    }
  }

  return (
    <div>
      <button onClick={onBack} disabled={executing}>
        ← 返回修改
      </button>
      <h2>確認執行：{task.name}</h2>

      <h3>參數</h3>
      <ul>
        {task.parameters.map((parameter) => (
          <li key={parameter.name}>
            <strong>{parameter.label}</strong>（{parameter.name}）：{values[parameter.name]}
          </li>
        ))}
      </ul>

      <h3>Steps</h3>
      {task.steps.map((step) => (
        <div key={step.id} style={{ marginBottom: '1rem' }}>
          <p>
            <strong>{step.id}</strong> → Target: {step.target}
          </p>
          {/* 佔位符刻意不展開：這是 SQL Template 原文，不是最終送出的字串 */}
          <pre style={{ background: '#f5f5f5', padding: '0.5rem', whiteSpace: 'pre-wrap' }}>{step.sql}</pre>
        </div>
      ))}

      {executeError && <p style={{ color: 'crimson' }}>{executeError}</p>}
      <button onClick={handleExecute} disabled={executing}>
        {executing ? '執行中…' : '執行'}
      </button>
    </div>
  );
}
