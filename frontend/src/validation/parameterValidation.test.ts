import { describe, expect, it } from 'vitest';
import { validateParameterValue, validateAll, hasAnyError } from './parameterValidation';
import type { ParameterView } from '../api/taskDetail';

const requiredParam: ParameterView = {
  name: 'userId',
  label: '使用者 ID',
  required: true,
  pattern: '^\\d{1,10}$',
  description: '',
};

const optionalParam: ParameterView = {
  name: 'note',
  label: '備註',
  required: false,
  pattern: null,
  description: '',
};

describe('validateParameterValue', () => {
  it('rejects empty value for a required parameter', () => {
    expect(validateParameterValue(requiredParam, '')).not.toBeNull();
  });

  it('accepts a value matching the pattern', () => {
    expect(validateParameterValue(requiredParam, '123')).toBeNull();
  });

  it('rejects a value that does not match the pattern', () => {
    expect(validateParameterValue(requiredParam, 'abc')).not.toBeNull();
  });

  it('does not require a value for an optional parameter', () => {
    expect(validateParameterValue(optionalParam, '')).toBeNull();
  });

  it('still validates pattern for an optional parameter once a value is given', () => {
    const patterned: ParameterView = { ...optionalParam, pattern: '^\\d+$' };
    expect(validateParameterValue(patterned, 'abc')).not.toBeNull();
    expect(validateParameterValue(patterned, '')).toBeNull();
  });
});

describe('validateAll / hasAnyError', () => {
  it('flags missing required fields and clears once filled correctly', () => {
    const parameters = [requiredParam, optionalParam];

    expect(hasAnyError(validateAll(parameters, {}))).toBe(true);
    expect(hasAnyError(validateAll(parameters, { userId: '42' }))).toBe(false);
  });
});
