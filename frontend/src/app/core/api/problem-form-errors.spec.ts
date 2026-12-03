import { HttpErrorResponse } from '@angular/common/http';
import { FormControl, FormGroup } from '@angular/forms';

import { SERVER_ERROR_KEY, applyProblemToForm } from './problem-form-errors';

describe('applyProblemToForm', () => {
  const FIELD_MESSAGE = 'must be exactly 10 digits';

  const form = (): FormGroup =>
    new FormGroup({ taxId: new FormControl(''), amount: new FormControl<number | null>(null) });

  const problem = (status: number, body: object): HttpErrorResponse =>
    new HttpErrorResponse({ status, error: body });

  it('attaches field violations to matching controls and returns no form message', () => {
    const group = form();

    const message = applyProblemToForm(group, problem(400, { status: 400, errors: [{ field: 'taxId', message: FIELD_MESSAGE }] }));

    expect(message).toBeNull();
    expect(group.get('taxId')?.errors?.[SERVER_ERROR_KEY]).toBe(FIELD_MESSAGE);
  });

  it('returns violations without a matching control as a form message', () => {
    const group = form();

    const message = applyProblemToForm(group, problem(400, { status: 400, errors: [{ field: 'unknown', message: 'bad' }] }));

    expect(message).toBe('bad');
  });

  it('returns the problem detail when there are no field violations', () => {
    const message = applyProblemToForm(form(), problem(422, { status: 422, detail: 'Company is not an active VAT payer' }));

    expect(message).toBe('Company is not an active VAT payer');
  });
});
