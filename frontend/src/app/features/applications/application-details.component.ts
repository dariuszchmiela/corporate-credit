import { HttpErrorResponse } from '@angular/common/http';
import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, ChangeDetectorRef, Component } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { BehaviorSubject, Observable, catchError, combineLatest, map, of, startWith, switchMap } from 'rxjs';

import { CreditApplicationApi } from '../../core/api/credit-application.api';
import { CreditApplicationResponse, Decision } from '../../core/api/credit-application.models';
import { AuthService } from '../../core/auth/auth.service';
import { applyProblemToForm } from '../../core/api/problem-form-errors';
import { problemMessage } from '../../core/api/problem-message';
import { firstError } from './field-errors';

export const REASON_MAX_LENGTH = 500;
export const NOT_FOUND_MESSAGE = 'Application not found';
const HTTP_NOT_FOUND = 404;
const HTTP_CONFLICT = 409;

interface DetailsViewModel {
  loading: boolean;
  error: string | null;
  application: CreditApplicationResponse | null;
}

@Component({
  selector: 'app-application-details',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './application-details.component.html',
  styleUrls: ['./application-details.component.scss'],
})
export class ApplicationDetailsComponent {
  readonly form = this.formBuilder.group({
    reason: ['', [Validators.maxLength(REASON_MAX_LENGTH)]],
  });
  readonly reasonMessages: Record<string, string> = {
    maxlength: `Reason can have at most ${REASON_MAX_LENGTH} characters`,
  };
  readonly viewModel$: Observable<DetailsViewModel>;
  readonly canDecide$: Observable<boolean> = this.auth.hasRole$('APPROVER');

  deciding = false;
  actionError: string | null = null;

  private readonly refresh$ = new BehaviorSubject<void>(undefined);

  constructor(
    private readonly formBuilder: NonNullableFormBuilder,
    private readonly api: CreditApplicationApi,
    private readonly auth: AuthService,
    private readonly route: ActivatedRoute,
    private readonly changeDetector: ChangeDetectorRef,
  ) {
    this.viewModel$ = combineLatest([this.route.paramMap, this.refresh$]).pipe(
      map(([params]) => params.get('id') ?? ''),
      switchMap((id) => this.load(id)),
    );
  }

  get reasonControl() {
    return this.form.controls.reason;
  }

  canReject(): boolean {
    return !this.deciding && this.reasonControl.value.trim().length > 0 && this.reasonControl.valid;
  }

  canApprove(): boolean {
    return !this.deciding && this.reasonControl.valid;
  }

  reasonError(): string | null {
    return firstError(this.reasonControl, this.reasonMessages);
  }

  approve(application: CreditApplicationResponse): void {
    this.decide(application.id, 'APPROVE');
  }

  reject(application: CreditApplicationResponse): void {
    if (this.canReject()) {
      this.decide(application.id, 'REJECT');
    }
  }

  private decide(id: string, decision: Decision): void {
    this.deciding = true;
    this.actionError = null;
    const reason: string = this.reasonControl.value.trim();
    this.api.decide(id, { decision, reason: reason || null }).subscribe({
      next: () => this.reload(),
      error: (error: unknown) => this.showDecisionFailure(error),
    });
  }

  private showDecisionFailure(error: unknown): void {
    this.deciding = false;
    this.actionError = applyProblemToForm(this.form, error);
    if (this.isStale(error)) {
      this.reload();
    }
    this.changeDetector.markForCheck();
  }

  private isStale(error: unknown): boolean {
    return error instanceof HttpErrorResponse && (error.status === HTTP_CONFLICT || error.status === HTTP_NOT_FOUND);
  }

  private reload(): void {
    this.deciding = false;
    this.form.reset();
    this.refresh$.next();
    this.changeDetector.markForCheck();
  }

  private load(id: string): Observable<DetailsViewModel> {
    return this.api.get(id).pipe(
      map((application) => ({ loading: false, error: null, application })),
      catchError((error: unknown) => of({ loading: false, error: this.loadMessage(error), application: null })),
      startWith({ loading: true, error: null, application: null }),
    );
  }

  private loadMessage(error: unknown): string {
    return error instanceof HttpErrorResponse && error.status === HTTP_NOT_FOUND ? NOT_FOUND_MESSAGE : problemMessage(error);
  }
}
