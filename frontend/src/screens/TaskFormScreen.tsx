import { useState } from 'react';
import { useTaskDetail } from '../api/useTaskDetail';
import { validateAll, hasAnyError } from '../validation/parameterValidation';

interface Props {
  taskId: string;
  onCancel: () => void;
  onSubmit: (values: Record<string, string>) => void;
}

export default function TaskFormScreen({ taskId, onCancel, onSubmit }: Props) {
  const { data: task, isLoading, isError } = useTaskDetail(taskId);
  const [values, setValues] = useState<Record<string, string>>({});
  const [touched, setTouched] = useState<Record<string, boolean>>({});

  if (isLoading) {
    return <p>載入中…</p>;
  }
  if (isError || !task) {
    return <p>Task 載入失敗，請重新整理頁面。</p>;
  }

  const errors = validateAll(task.parameters, values);
  const canSubmit = !hasAnyError(errors);

  return (
    <div>
      <button onClick={onCancel}>← 返回清單</button>
      <h2>{task.name}</h2>
      <p>{task.description}</p>
      <form
        onSubmit={(event) => {
          event.preventDefault();
          if (canSubmit) {
            onSubmit(values);
          }
        }}
      >
        {task.parameters.map((parameter) => (
          <div key={parameter.name} style={{ marginBottom: '1rem' }}>
            <label>
              {parameter.label}
              {parameter.required && ' *'}
              <br />
              <input
                type="text"
                value={values[parameter.name] ?? ''}
                onChange={(event) => setValues((prev) => ({ ...prev, [parameter.name]: event.target.value }))}
                onBlur={() => setTouched((prev) => ({ ...prev, [parameter.name]: true }))}
              />
            </label>
            <p style={{ fontSize: '0.85em', color: '#666', margin: '0.25rem 0' }}>{parameter.description}</p>
            {touched[parameter.name] && errors[parameter.name] && (
              <p style={{ color: 'crimson', margin: 0 }}>{errors[parameter.name]}</p>
            )}
          </div>
        ))}
        <button type="submit" disabled={!canSubmit}>
          下一步：確認
        </button>
      </form>
    </div>
  );
}
