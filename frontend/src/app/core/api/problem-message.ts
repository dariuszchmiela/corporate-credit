import { HttpErrorResponse } from '@angular/common/http';

import { ProblemDetail } from './credit-application.models';

export const NETWORK_ERROR_MESSAGE = 'Cannot reach the server';
export const UNKNOWN_ERROR_MESSAGE = 'Unexpected error';

export function problemMessage(error: unknown): string {
  if (!(error instanceof HttpErrorResponse)) {
    return UNKNOWN_ERROR_MESSAGE;
  }
  if (error.status === 0) {
    return NETWORK_ERROR_MESSAGE;
  }
  const problem: Partial<ProblemDetail> | null = error.error;
  return problem?.detail ?? problem?.title ?? UNKNOWN_ERROR_MESSAGE;
}
