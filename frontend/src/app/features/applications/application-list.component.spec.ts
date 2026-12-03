import { HttpErrorResponse } from '@angular/common/http';
import { Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { TestBed } from '@angular/core/testing';
import { Observable, Subject, of, throwError } from 'rxjs';

import { FlashMessageService } from '../../core/ui/flash-message.service';
import { AuthService } from '../../core/auth/auth.service';
import { CreditApplicationApi } from '../../core/api/credit-application.api';
import {
  CreditApplicationListQuery,
  CreditApplicationResponse,
  PageResponse,
} from '../../core/api/credit-application.models';
import { ApplicationListComponent } from './application-list.component';

describe('ApplicationListComponent', () => {
  const LIST_URL = '/applications';

  const application = (overrides: Partial<CreditApplicationResponse>): CreditApplicationResponse => ({
    id: '11111111-1111-1111-1111-111111111111',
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

  const page = (content: CreditApplicationResponse[], pageNumber = 0, totalPages = 1): PageResponse<CreditApplicationResponse> => ({
    content,
    page: pageNumber,
    size: 20,
    totalElements: content.length,
    totalPages,
  });

  let listSpy: jasmine.Spy<(query: CreditApplicationListQuery) => Observable<PageResponse<CreditApplicationResponse>>>;
  let router: Router;
  let canCreate: boolean;

  async function open(url = LIST_URL): Promise<{ harness: RouterTestingHarness; element: HTMLElement }> {
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(url, ApplicationListComponent);
    harness.detectChanges();
    return { harness, element: harness.routeNativeElement as HTMLElement };
  }

  async function settle(harness: RouterTestingHarness): Promise<void> {
    await new Promise<void>((resolve) => setTimeout(resolve));
    harness.detectChanges();
  }

  beforeEach(() => {
    canCreate = true;
    listSpy = jasmine.createSpy('list').and.returnValue(
      of(
        page([
          application({}),
          application({ id: '22222222-2222-2222-2222-222222222222', companyName: 'Beta SA', currency: 'EUR', status: 'APPROVED', termMonths: 12 }),
        ]),
      ),
    );
    TestBed.configureTestingModule({
      providers: [provideRouter([{ path: 'applications', component: ApplicationListComponent }, { path: 'applications/:id', component: ApplicationListComponent }]), { provide: CreditApplicationApi, useValue: { list: listSpy } }, { provide: AuthService, useValue: { hasRole$: (role: string) => of(canCreate && role === 'ANALYST') } }],
    });
    router = TestBed.inject(Router);
  });

  it('renders a row per application with company, tax id, amount with currency, term, status and date', async () => {
    const { element } = await open();

    const rows = element.querySelectorAll('.application-row');
    expect(rows.length).toBe(2);
    const first = rows[0].textContent ?? '';
    expect(first).toContain('Acme Sp. z o.o.');
    expect(first).toContain('1234567890');
    expect(first).toContain('PLN');
    expect(first).toContain('250,000.50');
    expect(first).toContain('36');
    expect(first).toContain('SUBMITTED');
    expect(first).toContain('2026-01-15');
    expect(rows[1].textContent).toContain('EUR');
  });

  it('requests the first page, newest first, when the URL has no parameters', async () => {
    await open();

    expect(listSpy).toHaveBeenCalledWith({ status: undefined, page: 0, size: 20, sortField: 'createdAt', sortDirection: 'desc' });
  });

  it('restores the state from the URL query parameters', async () => {
    const { element } = await open('/applications?status=REJECTED&page=2&sort=amount,desc');

    expect(listSpy).toHaveBeenCalledWith({ status: 'REJECTED', page: 2, size: 20, sortField: 'amount', sortDirection: 'desc' });
    expect((element.querySelector('#status-filter') as HTMLSelectElement).value).toBe('REJECTED');
  });

  it('changing the status filter changes the query parameters and reloads', async () => {
    const { harness, element } = await open('/applications?page=3');
    const select = element.querySelector('#status-filter') as HTMLSelectElement;

    select.value = 'APPROVED';
    select.dispatchEvent(new Event('change'));
    await settle(harness);

    expect(router.url).toContain('status=APPROVED');
    expect(router.url).not.toContain('page=');
    expect(listSpy).toHaveBeenCalledWith(jasmine.objectContaining({ status: 'APPROVED', page: 0 }));
  });

  it('next and previous buttons move through pages and respect the bounds', async () => {
    listSpy.and.returnValue(of(page([application({})], 0, 3)));
    const { harness, element } = await open();
    const previous = element.querySelector('.previous') as HTMLButtonElement;
    const next = element.querySelector('.next') as HTMLButtonElement;
    expect(previous.disabled).toBeTrue();
    expect(next.disabled).toBeFalse();

    next.click();
    await settle(harness);

    expect(router.url).toContain('page=1');
    expect(listSpy).toHaveBeenCalledWith(jasmine.objectContaining({ page: 1 }));
  });

  it('clicking a sortable header sorts ascending and then toggles to descending', async () => {
    const { harness, element } = await open();
    const amountHeader = element.querySelector('[data-sort="amount"]') as HTMLButtonElement;

    amountHeader.click();
    await settle(harness);
    expect(router.url).toContain('sort=amount,asc');
    expect(listSpy).toHaveBeenCalledWith(jasmine.objectContaining({ sortField: 'amount', sortDirection: 'asc' }));

    harness.detectChanges();
    (element.querySelector('[data-sort="amount"]') as HTMLButtonElement).click();
    await settle(harness);
    expect(router.url).toContain('sort=amount,desc');
  });

  it('shows the detail of the problem returned by the API', async () => {
    listSpy.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 400, error: { status: 400, detail: 'Request validation failed' } })),
    );

    const { element } = await open();

    expect(element.querySelector('.error')?.textContent).toContain('Request validation failed');
    expect(element.querySelectorAll('.application-row').length).toBe(0);
  });

  it('shows a loading indicator until the response arrives', async () => {
    const response = new Subject<PageResponse<CreditApplicationResponse>>();
    listSpy.and.returnValue(response);

    const { harness, element } = await open();
    expect(element.querySelector('.loading')).not.toBeNull();

    response.next(page([application({})]));
    harness.detectChanges();

    expect(element.querySelector('.loading')).toBeNull();
    expect(element.querySelectorAll('.application-row').length).toBe(1);
  });

  it('navigates to the details when a row is clicked', async () => {
    const { harness, element } = await open();

    element.querySelector<HTMLElement>('.application-row')?.click();
    await settle(harness);

    expect(router.url).toBe('/applications/11111111-1111-1111-1111-111111111111');
  });

  it('shows the flash message until dismissed', async () => {
    TestBed.inject(FlashMessageService).show('No access');
    const { harness, element } = await open();

    expect(element.querySelector('.flash')?.textContent).toContain('No access');

    element.querySelector<HTMLButtonElement>('.dismiss')?.click();
    harness.detectChanges();

    expect(element.querySelector('.flash')).toBeNull();
  });

  it('hides the new application link for users without the ANALYST role', async () => {
    canCreate = false;
    const { element } = await open();

    expect(element.querySelector('.new-application')).toBeNull();
  });

  it('links to the new application form', async () => {
    const { element } = await open();

    const link = element.querySelector<HTMLAnchorElement>('.new-application');

    expect(link?.getAttribute('href')).toBe('/applications/new');
  });
});
