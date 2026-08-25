import { useTaskDetail } from '../api/useTaskDetail';

interface Props {
  taskId: string;
  values: Record<string, string>;
  onBack: () => void;
}

export default function ConfirmationScreen({ taskId, values, onBack }: Props) {
  const { data: task, isLoading, isError } = useTaskDetail(taskId);

  if (isLoading) {
    return <p>載入中…</p>;
  }
  if (isError || !task) {
    return <p>Task 載入失敗，請重新整理頁面。</p>;
  }

  return (
    <div>
      <button onClick={onBack}>← 返回修改</button>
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

      <p style={{ color: '#666' }}>執行按鈕留到下一張票（單步驟執行與影響列數護欄）。</p>
    </div>
  );
}
