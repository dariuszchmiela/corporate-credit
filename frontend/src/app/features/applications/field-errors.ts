import { AbstractControl } from '@angular/forms';

import { SERVER_ERROR_KEY } from '../../core/api/problem-form-errors';

export function firstError(control: AbstractControl, messages: Record<string, string>): string | null {
  if (!control.errors || !(control.touched || control.dirty)) {
    return null;
  }
  const serverMessage: string | undefined = control.errors[SERVER_ERROR_KEY];
  if (serverMessage) {
    return serverMessage;
  }
  const key: string | undefined = Object.keys(control.errors).find((candidate) => messages[candidate]);
  return key ? messages[key] : null;
}
