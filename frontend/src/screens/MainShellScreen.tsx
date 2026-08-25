import { useState } from 'react';
import TaskListScreen from './TaskListScreen';
import TaskFormScreen from './TaskFormScreen';
import ConfirmationScreen from './ConfirmationScreen';

interface Props {
  username: string;
}

type View =
  | { stage: 'list' }
  | { stage: 'form'; taskId: string }
  | { stage: 'confirm'; taskId: string; values: Record<string, string> };

export default function MainShellScreen({ username }: Props) {
  const [view, setView] = useState<View>({ stage: 'list' });

  return (
    <div>
      <header>
        <h1>Operation Tools</h1>
        <p>已登入：{username}</p>
      </header>

      {view.stage === 'list' && (
        <TaskListScreen onSelectTask={(taskId) => setView({ stage: 'form', taskId })} />
      )}

      {view.stage === 'form' && (
        <TaskFormScreen
          taskId={view.taskId}
          onCancel={() => setView({ stage: 'list' })}
          onSubmit={(values) => setView({ stage: 'confirm', taskId: view.taskId, values })}
        />
      )}

      {view.stage === 'confirm' && (
        <ConfirmationScreen
          taskId={view.taskId}
          values={view.values}
          onBack={() => setView({ stage: 'form', taskId: view.taskId })}
        />
      )}
    </div>
  );
}
