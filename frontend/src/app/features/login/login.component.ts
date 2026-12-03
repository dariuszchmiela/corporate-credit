import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, ChangeDetectorRef, Component } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';

import { AuthService } from '../../core/auth/auth.service';
import { problemMessage } from '../../core/api/problem-message';

export const DEFAULT_RETURN_URL = '/applications';
export const INVALID_CREDENTIALS_MESSAGE = 'Invalid login or password';
const HTTP_UNAUTHORIZED = 401;
const LOCAL_URL_PATTERN = /^\/(?!\/)/;

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.scss'],
})
export class LoginComponent {
  readonly form = this.formBuilder.group({
    username: ['', Validators.required],
    password: ['', Validators.required],
  });

  submitting = false;
  error: string | null = null;

  constructor(
    private readonly formBuilder: NonNullableFormBuilder,
    private readonly auth: AuthService,
    private readonly router: Router,
    private readonly route: ActivatedRoute,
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
    this.submitting = true;
    this.error = null;
    const { username, password } = this.form.getRawValue();
    this.auth.login(username, password).subscribe({
      next: () => this.router.navigateByUrl(this.returnUrl()),
      error: (error: unknown) => this.showFailure(error),
    });
  }

  private returnUrl(): string {
    const requested: string | null = this.route.snapshot.queryParamMap.get('returnUrl');
    return requested && LOCAL_URL_PATTERN.test(requested) ? requested : DEFAULT_RETURN_URL;
  }

  private showFailure(error: unknown): void {
    this.submitting = false;
    this.error = this.isUnauthorized(error) ? INVALID_CREDENTIALS_MESSAGE : problemMessage(error);
    this.changeDetector.markForCheck();
  }

  private isUnauthorized(error: unknown): boolean {
    return error instanceof HttpErrorResponse && error.status === HTTP_UNAUTHORIZED;
  }
}
