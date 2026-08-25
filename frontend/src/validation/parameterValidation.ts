import type { ParameterView } from '../api/taskDetail';

export function validateParameterValue(parameter: ParameterView, value: string): string | null {
  if (parameter.required && value.trim() === '') {
    return '此欄位為必填';
  }
  if (parameter.pattern && value !== '' && !new RegExp(parameter.pattern).test(value)) {
    return '格式不符';
  }
  return null;
}

export function validateAll(
  parameters: ParameterView[],
  values: Record<string, string>,
): Record<string, string | null> {
  const errors: Record<string, string | null> = {};
  for (const parameter of parameters) {
    errors[parameter.name] = validateParameterValue(parameter, values[parameter.name] ?? '');
  }
  return errors;
}

export function hasAnyError(errors: Record<string, string | null>): boolean {
  return Object.values(errors).some((error) => error !== null);
}
