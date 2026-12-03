import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnDestroy } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Observable, catchError, map, of, startWith, switchMap, tap } from 'rxjs';

import { CreditApplicationApi } from '../../core/api/credit-application.api';
import {
  ApplicationStatus,
  CreditApplicationListQuery,
  CreditApplicationResponse,
  PageResponse,
  SortField,
} from '../../core/api/credit-application.models';
import { AuthService } from '../../core/auth/auth.service';
import { FlashMessageService } from '../../core/ui/flash-message.service';
import { problemMessage } from '../../core/api/problem-message';
import { STATUSES, queryFromParams } from './list-query';

export type StatusFilter = ApplicationStatus | '';

interface ListViewModel {
  loading: boolean;
  error: string | null;
  page: PageResponse<CreditApplicationResponse> | null;
  query: CreditApplicationListQuery;
}

@Component({
  selector: 'app-application-list',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './application-list.component.html',
  styleUrls: ['./application-list.component.scss'],
})
export class ApplicationListComponent implements OnDestroy {
  readonly statuses: ApplicationStatus[] = STATUSES;
  readonly statusControl = new FormControl<StatusFilter>('', { nonNullable: true });
  readonly viewModel$: Observable<ListViewModel>;
  readonly flashMessage$: Observable<string | null> = this.flash.message$;
  readonly canCreate$: Observable<boolean> = this.auth.hasRole$('ANALYST');

  constructor(
    private readonly api: CreditApplicationApi,
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly auth: AuthService,
    private readonly flash: FlashMessageService,
  ) {
    this.viewModel$ = this.route.queryParamMap.pipe(
      map(queryFromParams),
      tap((query) => this.statusControl.setValue(query.status ?? '', { emitEvent: false })),
      switchMap((query) => this.load(query)),
    );
  }

  dismissFlash(): void {
    this.flash.clear();
  }

  ngOnDestroy(): void {
    this.flash.clear();
  }

  onStatusChange(): void {
    this.navigate({ status: this.statusControl.value || null, page: null });
  }

  previous(query: CreditApplicationListQuery): void {
    this.navigate({ page: query.page - 1 });
  }

  next(query: CreditApplicationListQuery): void {
    this.navigate({ page: query.page + 1 });
  }

  sortBy(field: SortField, query: CreditApplicationListQuery): void {
    const direction = query.sortField === field && query.sortDirection === 'asc' ? 'desc' : 'asc';
    this.navigate({ sort: `${field},${direction}`, page: null });
  }

  ariaSort(field: SortField, query: CreditApplicationListQuery): string {
    if (query.sortField !== field) {
      return 'none';
    }
    return query.sortDirection === 'asc' ? 'ascending' : 'descending';
  }

  open(id: string): void {
    this.router.navigate(['/applications', id]);
  }

  trackById(_index: number, application: CreditApplicationResponse): string {
    return application.id;
  }

  private load(query: CreditApplicationListQuery): Observable<ListViewModel> {
    return this.api.list(query).pipe(
      map((page) => ({ loading: false, error: null, page, query })),
      catchError((error: unknown) => of({ loading: false, error: problemMessage(error), page: null, query })),
      startWith({ loading: true, error: null, page: null, query }),
    );
  }

  private navigate(queryParams: Record<string, string | number | null>): void {
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams,
      queryParamsHandling: 'merge',
    });
  }
}
