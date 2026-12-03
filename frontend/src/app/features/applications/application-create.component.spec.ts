import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Subject, of, throwError } from 'rxjs';

import { CreditApplicationApi } from '../../core/api/credit-application.api';
import { CreditApplicationResponse } from '../../core/api/credit-application.models';
import { ApplicationCreateComponent } from './application-create.component';

describe('ApplicationCreateComponent', () => {
  const CREATE_URL = '/applications/new';
  const CREATED_ID = '33333333-3333-3333-3333-333333333333';

  const created: CreditApplicationResponse = {
    id: CREATED_ID,
    companyName: 'Acme',
    taxId: '1234567890',
    amount: 1000.5,
    currency: 'PLN',
    termMonths: 12,
    status: 'SUBMITTED',
    createdAt: '2026-01-15T10:00:00Z',
    decidedAt: null,
    decisionReason: null,
  };

  let createSpy: jasmine.Spy;
  let element: HTMLElement;
  let harness: RouterTestingHarness;

  async function open(): Promise<void> {
    harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(CREATE_URL, ApplicationCreateComponent);
    element = harness.routeNativeElement as HTMLElement;
    harness.detectChanges();
  }

  function fill(id: string, value: string): void {
    const input = element.querySelector<HTMLInputElement>(`#${id}`) as HTMLInputElement;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }

  function fillValid(): void {
    fill('companyName', 'Acme');
    fill('taxId', '1234567890');
    fill('amount', '1000.50');
    fill('termMonths', '12');
  }

  function submit(): void {
    element.querySelector<HTMLFormElement>('form')?.dispatchEvent(new Event('submit'));
    harness.detectChanges();
  }

  function errorFor(field: string): string | null {
    return element.querySelector(`[data-error="${field}"]`)?.textContent?.trim() ?? null;
  }

  beforeEach(() => {
    createSpy = jasmine.createSpy('create').and.returnValue(of(created));
    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: 'applications/new', component: ApplicationCreateComponent }, { path: 'applications/:id', component: ApplicationCreateComponent }]),
        { provide: CreditApplicationApi, useValue: { create: createSpy } },
      ],
    });
  });

  it('does not send an invalid form and shows client-side errors', async () => {
    await open();
    fill('taxId', '123');
    fill('amount', '10.123');
    fill('termMonths', '121');

    submit();

    expect(createSpy).not.toHaveBeenCalled();
    expect(errorFor('companyName')).toContain('required');
    expect(errorFor('taxId')).toContain('10 digits');
    expect(errorFor('amount')).toContain('2 decimal');
    expect(errorFor('termMonths')).toContain('at most 120');
  });

  it('rejects a zero amount and a zero term', async () => {
    await open();
    fillValid();
    fill('amount', '0');
    fill('termMonths', '0');

    submit();

    expect(errorFor('amount')).toContain('greater than 0');
    expect(errorFor('termMonths')).toContain('at least 1');
  });

  it('sends the typed request and navigates to the details after creation', async () => {
    await open();
    const router = TestBed.inject(Router);
    fillValid();

    submit();
    await new Promise<void>((resolve) => setTimeout(resolve));

    expect(createSpy).toHaveBeenCalledWith({
      companyName: 'Acme',
      taxId: '1234567890',
      amount: 1000.5,
      currency: 'PLN',
      termMonths: 12,
    });
    expect(router.url).toBe(`/applications/${CREATED_ID}`);
  });

  it('shows field errors from a 400 problem under the right fields', async () => {
    createSpy.and.returnValue(
      throwError(() => new HttpErrorResponse({
        status: 400,
        error: { status: 400, errors: [{ field: 'amount', message: 'amount above the limit' }, { field: 'termMonths', message: 'term below the limit' }] },
      })),
    );
    await open();
    fillValid();

    submit();

    expect(errorFor('amount')).toBe('amount above the limit');
    expect(errorFor('termMonths')).toBe('term below the limit');
    expect(element.querySelector('.form-error')).toBeNull();
  });

  it('shows a 422 problem above the form', async () => {
    createSpy.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 422, error: { status: 422, detail: 'Company is not an active VAT payer' } })),
    );
    await open();
    fillValid();

    submit();

    expect(element.querySelector('.form-error')?.textContent).toContain('Company is not an active VAT payer');
  });

  it('shows a 503 problem above the form', async () => {
    createSpy.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 503, error: { status: 503, detail: 'VAT white list is unavailable' } })),
    );
    await open();
    fillValid();

    submit();

    expect(element.querySelector('.form-error')?.textContent).toContain('VAT white list is unavailable');
  });

  it('blocks the submit button and ignores repeated submits while sending', async () => {
    const pending = new Subject<CreditApplicationResponse>();
    createSpy.and.returnValue(pending);
    await open();
    fillValid();

    submit();
    submit();

    expect(element.querySelector<HTMLButtonElement>('.submit')?.disabled).toBeTrue();
    expect(createSpy).toHaveBeenCalledTimes(1);
  });

  it('enables the button again after a failure', async () => {
    createSpy.and.returnValue(throwError(() => new HttpErrorResponse({ status: 503, error: { status: 503 } })));
    await open();
    fillValid();

    submit();

    expect(element.querySelector<HTMLButtonElement>('.submit')?.disabled).toBeFalse();
  });
});
