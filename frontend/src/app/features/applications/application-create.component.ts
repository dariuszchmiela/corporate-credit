import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, ChangeDetectorRef, Component } from '@angular/core';
import { AbstractControl, NonNullableFormBuilder, ReactiveFormsModule, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import { CreditApplicationApi } from '../../core/api/credit-application.api';
import { CreditApplicationRequest, CreditApplicationResponse, CreditCurrency } from '../../core/api/credit-application.models';
import { applyProblemToForm } from '../../core/api/problem-form-errors';
import { firstError } from './field-errors';

export const COMPANY_NAME_MAX_LENGTH = 200;
export const TAX_ID_PATTERN = /^\d{10}$/;
export const NOT_BLANK_PATTERN = /\S/;
export const MIN_AMOUNT = 0.01;
export const AMOUNT_PATTERN = /^\d+(\.\d{1,2})?$/;
export const INTEGER_PATTERN = /^\d+$/;
export const MIN_TERM_MONTHS = 1;
export const MAX_TERM_MONTHS = 120;
export const CURRENCIES: CreditCurrency[] = ['PLN', 'EUR'];
export const DEFAULT_CURRENCY: CreditCurrency = 'PLN';

const amountScale: ValidatorFn = (control: AbstractControl): ValidationErrors | null =>
  control.value === null || AMOUNT_PATTERN.test(String(control.value)) ? null : { scale: true };

@Component({
  selector: 'app-application-create',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './application-create.component.html',
  styleUrls: ['./application-create.component.scss'],
})
export class ApplicationCreateComponent {
  readonly currencies: CreditCurrency[] = CURRENCIES;
  readonly form = this.formBuilder.group({
    companyName: ['', [Validators.required, Validators.pattern(NOT_BLANK_PATTERN), Validators.maxLength(COMPANY_NAME_MAX_LENGTH)]],
    taxId: ['', [Validators.required, Validators.pattern(TAX_ID_PATTERN)]],
    amount: this.formBuilder.control<number | null>(null, [Validators.required, Validators.min(MIN_AMOUNT), amountScale]),
    currency: this.formBuilder.control<CreditCurrency>(DEFAULT_CURRENCY, Validators.required),
    termMonths: this.formBuilder.control<number | null>(null, [
      Validators.required,
      Validators.pattern(INTEGER_PATTERN),
      Validators.min(MIN_TERM_MONTHS),
      Validators.max(MAX_TERM_MONTHS),
    ]),
  });

  submitting = false;
  formError: string | null = null;

  readonly companyNameMessages: Record<string, string> = {
    required: 'Company name is required',
    pattern: 'Company name is required',
    maxlength: `Company name can have at most ${COMPANY_NAME_MAX_LENGTH} characters`,
  };
  readonly taxIdMessages: Record<string, string> = {
    required: 'Tax ID is required',
    pattern: 'Tax ID must be exactly 10 digits',
  };
  readonly amountMessages: Record<string, string> = {
    required: 'Amount is required',
    min: 'Amount must be greater than 0',
    scale: 'Amount can have at most 2 decimal places',
  };
  readonly termMessages: Record<string, string> = {
    required: 'Term is required',
    pattern: 'Term must be a whole number',
    min: `Term must be at least ${MIN_TERM_MONTHS} month`,
    max: `Term can be at most ${MAX_TERM_MONTHS} months`,
  };

  constructor(
    private readonly formBuilder: NonNullableFormBuilder,
    private readonly api: CreditApplicationApi,
    private readonly router: Router,
    private readonly changeDetector: ChangeDetectorRef,
  ) {}

  submit(): void {
    if (this.submitting) {
      return;
    }
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.send(this.toRequest());
  }

  error(name: 'companyName' | 'taxId' | 'amount' | 'termMonths', messages: Record<string, string>): string | null {
    return firstError(this.form.controls[name], messages);
  }

  private toRequest(): CreditApplicationRequest {
    const value = this.form.getRawValue();
    return { ...value, amount: Number(value.amount), termMonths: Number(value.termMonths) };
  }

  private send(request: CreditApplicationRequest): void {
    this.submitting = true;
    this.formError = null;
    this.api.create(request).subscribe({
      next: (created) => this.showDetails(created),
      error: (error: unknown) => this.showFailure(error),
    });
  }

  private showDetails(created: CreditApplicationResponse): void {
    this.router.navigate(['/applications', created.id]);
  }

  private showFailure(error: unknown): void {
    this.formError = applyProblemToForm(this.form, error);
    this.submitting = false;
    this.changeDetector.markForCheck();
  }
}
