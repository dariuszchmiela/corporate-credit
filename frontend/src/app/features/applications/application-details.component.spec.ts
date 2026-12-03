import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { of, throwError } from 'rxjs';

import { AuthService } from '../../core/auth/auth.service';
import { CreditApplicationApi } from '../../core/api/credit-application.api';
import { CreditApplicationResponse } from '../../core/api/credit-application.models';
import { ApplicationDetailsComponent } from './application-details.component';

describe('ApplicationDetailsComponent', () => {
  const ID = '11111111-1111-1111-1111-111111111111';
  const DETAILS_URL = `/applications/${ID}`;

  const application = (overrides: Partial<CreditApplicationResponse> = {}): CreditApplicationResponse => ({
    id: ID,
    companyName: 'Acme Sp. z o.o.',
    taxId: '1234567890',
    amount: 250000.5,
    currency: 'PLN',
    termMonths: 36,
    status: 'SUBMITTED',
    createdAt: '2026-01-15T10:00:00Z',
    decidedAt: null,
    decisionReason: null,
    ...overrides,
  });

  let getSpy: jasmine.Spy;
  let decideSpy: jasmine.Spy;
  let element: HTMLElement;
  let harness: RouterTestingHarness;
  let isApprover: boolean;

  async function open(): Promise<void> {
    harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(DETAILS_URL, ApplicationDetailsComponent);
    element = harness.routeNativeElement as HTMLElement;
    harness.detectChanges();
  }

  function typeReason(value: string): void {
    const textarea = element.querySelector<HTMLTextAreaElement>('#reason') as HTMLTextAreaElement;
    textarea.value = value;
    textarea.dispatchEvent(new Event('input'));
    harness.detectChanges();
  }

  function click(selector: string): void {
    element.querySelector<HTMLButtonElement>(selector)?.click();
    harness.detectChanges();
  }

  beforeEach(() => {
    isApprover = true;
    getSpy = jasmine.createSpy('get').and.returnValue(of(application()));
    decideSpy = jasmine.createSpy('decide').and.returnValue(of(application({ status: 'APPROVED' })));
    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: 'applications/:id', component: ApplicationDetailsComponent }]),
        { provide: CreditApplicationApi, useValue: { get: getSpy, decide: decideSpy } },
        { provide: AuthService, useValue: { hasRole$: (role: string) => of(isApprover && role === 'APPROVER') } },
      ],
    });
  });

  it('shows all fields of the application', async () => {
    getSpy.and.returnValue(
      of(application({ status: 'REJECTED', decidedAt: '2026-01-16T09:30:00Z', decisionReason: 'Too risky' })),
    );

    await open();

    const text = element.textContent ?? '';
    expect(getSpy).toHaveBeenCalledWith(ID);
    expect(text).toContain('Acme Sp. z o.o.');
    expect(text).toContain('1234567890');
    expect(text).toContain('PLN');
    expect(text).toContain('250,000.50');
    expect(text).toContain('36');
    expect(text).toContain('REJECTED');
    expect(text).toContain('2026-01-16');
    expect(text).toContain('Too risky');
  });

  it('shows the decision panel only for SUBMITTED applications', async () => {
    await open();
    expect(element.querySelector('.decision-panel')).not.toBeNull();
  });

  it('hides the decision panel from users without the APPROVER role', async () => {
    isApprover = false;

    await open();

    expect(element.textContent).toContain('Acme Sp. z o.o.');
    expect(element.querySelector('.decision-panel')).toBeNull();
  });

  it('hides the decision panel for decided applications', async () => {
    getSpy.and.returnValue(of(application({ status: 'APPROVED' })));

    await open();

    expect(element.querySelector('.decision-panel')).toBeNull();
  });

  it('blocks Reject until a reason is given', async () => {
    await open();
    expect(element.querySelector<HTMLButtonElement>('.reject')?.disabled).toBeTrue();

    click('.reject');
    expect(decideSpy).not.toHaveBeenCalled();

    typeReason('   ');
    expect(element.querySelector<HTMLButtonElement>('.reject')?.disabled).toBeTrue();

    typeReason('Too risky');
    expect(element.querySelector<HTMLButtonElement>('.reject')?.disabled).toBeFalse();
  });

  it('blocks Reject when the reason is longer than 500 characters', async () => {
    await open();

    typeReason('x'.repeat(501));

    expect(element.querySelector<HTMLButtonElement>('.reject')?.disabled).toBeTrue();
    expect(element.querySelector('[data-error="reason"]')?.textContent).toContain('at most 500');
  });

  it('sends a rejection with the reason and reloads the application', async () => {
    await open();
    typeReason('Too risky');

    click('.reject');

    expect(decideSpy).toHaveBeenCalledWith(ID, { decision: 'REJECT', reason: 'Too risky' });
    expect(getSpy).toHaveBeenCalledTimes(2);
  });

  it('approves without a reason', async () => {
    await open();

    click('.approve');

    expect(decideSpy).toHaveBeenCalledWith(ID, { decision: 'APPROVE', reason: null });
  });

  it('shows the message and reloads the data on 409', async () => {
    decideSpy.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 409, error: { status: 409, detail: 'Application already decided' } })),
    );
    await open();

    click('.approve');

    expect(element.querySelector('.action-error')?.textContent).toContain('Application already decided');
    expect(getSpy).toHaveBeenCalledTimes(2);
  });

  it('shows a not found message on 404', async () => {
    getSpy.and.returnValue(throwError(() => new HttpErrorResponse({ status: 404, error: { status: 404, detail: 'x' } })));

    await open();

    expect(element.textContent).toContain('Application not found');
    expect(element.querySelector('.decision-panel')).toBeNull();
  });
});
