import { HttpErrorResponse } from '@angular/common/http';
import { AbstractControl, FormGroup } from '@angular/forms';

import { FieldViolation } from './credit-application.models';
import { problemMessage } from './problem-message';

export const SERVER_ERROR_KEY = 'server';

export function applyProblemToForm(form: FormGroup, error: unknown): string | null {
  const violations: FieldViolation[] = fieldViolations(error);
  if (violations.length === 0) {
    return problemMessage(error);
  }
  const unmatched: FieldViolation[] = violations.filter((violation) => !attachToControl(form, violation));
  return unmatched.length === 0 ? null : unmatched.map((violation) => violation.message).join('; ');
}

function fieldViolations(error: unknown): FieldViolation[] {
  if (!(error instanceof HttpErrorResponse)) {
    return [];
  }
  const errors: unknown = error.error?.errors;
  return Array.isArray(errors) ? errors : [];
}

function attachToControl(form: FormGroup, violation: FieldViolation): boolean {
  const control: AbstractControl | null = form.get(violation.field);
  if (!control) {
    return false;
  }
  control.setErrors({ [SERVER_ERROR_KEY]: violation.message });
  control.markAsTouched();
  return true;
}
