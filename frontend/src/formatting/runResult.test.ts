import { describe, expect, it } from 'vitest';
import { formatRunResultAsText } from './runResult';
import type { RunResult } from '../api/runTask';

describe('formatRunResultAsText', () => {
  it('includes the run id, overall status, and each step', () => {
    const result: RunResult = {
      runId: 'abc-123',
      status: 'SUCCESS',
      steps: [{ stepId: 'zero-quota', status: 'COMMITTED', affectedRows: 1, errorMessage: null }],
    };

    const text = formatRunResultAsText(result);

    expect(text).toContain('abc-123');
    expect(text).toContain('SUCCESS');
    expect(text).toContain('zero-quota');
    expect(text).toContain('COMMITTED');
  });

  it('includes the error message for a failed step', () => {
    const result: RunResult = {
      runId: 'abc-123',
      status: 'FAILED',
      steps: [{ stepId: 'zero-quota', status: 'FAILED', affectedRows: 0, errorMessage: 'ORA-00001' }],
    };

    expect(formatRunResultAsText(result)).toContain('ORA-00001');
  });

  it('omits the error line when there is none', () => {
    const result: RunResult = {
      runId: 'abc-123',
      status: 'SUCCESS',
      steps: [{ stepId: 'zero-quota', status: 'COMMITTED', affectedRows: 1, errorMessage: null }],
    };

    expect(formatRunResultAsText(result)).not.toContain('錯誤');
  });
});
