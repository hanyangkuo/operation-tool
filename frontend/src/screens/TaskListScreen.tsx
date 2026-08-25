import { useMemo, useState } from 'react';
import { useTasks } from '../api/useTasks';

interface Props {
  onSelectTask: (taskId: string) => void;
}

export default function TaskListScreen({ onSelectTask }: Props) {
  const { data: tasks, isLoading, isError } = useTasks();
  const [selectedCategory, setSelectedCategory] = useState<string | null>(null);
  const [query, setQuery] = useState('');

  const categories = useMemo(() => {
    if (!tasks) {
      return [];
    }
    return Array.from(new Set(tasks.map((task) => task.category))).sort();
  }, [tasks]);

  const filtered = useMemo(() => {
    if (!tasks) {
      return [];
    }
    const lowerQuery = query.trim().toLowerCase();
    return tasks.filter((task) => {
      if (selectedCategory && task.category !== selectedCategory) {
        return false;
      }
      if (!lowerQuery) {
        return true;
      }
      return [task.id, task.name, task.description, task.category].some((field) =>
        field.toLowerCase().includes(lowerQuery),
      );
    });
  }, [tasks, selectedCategory, query]);

  if (isLoading) {
    return <p>載入中…</p>;
  }
  if (isError) {
    return <p>Task 清單載入失敗，請重新整理頁面。</p>;
  }

  return (
    <div style={{ display: 'flex', gap: '2rem' }}>
      <aside style={{ minWidth: '10rem' }}>
        <h2>Category</h2>
        <ul style={{ listStyle: 'none', padding: 0 }}>
          <li>
            <button onClick={() => setSelectedCategory(null)} disabled={selectedCategory === null}>
              全部
            </button>
          </li>
          {categories.map((category) => (
            <li key={category}>
              <button onClick={() => setSelectedCategory(category)} disabled={selectedCategory === category}>
                {category}
              </button>
            </li>
          ))}
        </ul>
      </aside>
      <main style={{ flex: 1 }}>
        <input
          type="search"
          placeholder="搜尋 Task…"
          value={query}
          onChange={(event) => setQuery(event.target.value)}
        />
        <ul style={{ listStyle: 'none', padding: 0 }}>
          {filtered.map((task) => (
            <li key={task.id} style={{ opacity: task.available ? 1 : 0.5, padding: '0.5rem 0' }}>
              <button
                onClick={() => onSelectTask(task.id)}
                disabled={!task.available}
                style={{ textAlign: 'left', display: 'block', width: '100%' }}
              >
                <strong>{task.name}</strong>
                {!task.available && <span> （目前無法使用）</span>}
                <p>{task.description}</p>
              </button>
            </li>
          ))}
        </ul>
        {filtered.length === 0 && <p>沒有符合的 Task。</p>}
      </main>
    </div>
  );
}
