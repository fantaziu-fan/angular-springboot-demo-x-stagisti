import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { Router, RouterLink } from '@angular/router';
import { AuthApiService } from '../../core/api/auth-api/auth-api.service';
import { AuthService } from '../../core/auth/auth.service';
import { ErrorMessageComponent, ApiError } from '../../shared/components/error-message/error-message.component';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule, RouterLink, ErrorMessageComponent],
  template: `
    <div class="auth-page">
      <div class="auth-card">
        <h1>Login</h1>
        <p>Sign in to OpenTrivia Admin</p>

        <form (ngSubmit)="onSubmit()">
          <div class="form-field">
            <label for="email">Email</label>
            <input id="email" type="email" name="email" [(ngModel)]="email"
                   autocomplete="email" required placeholder="you@example.com" />
          </div>

          <div class="form-field">
            <label for="password">Password</label>
            <input id="password" type="password" name="password" [(ngModel)]="password"
                   autocomplete="current-password" required placeholder="••••••••" />
          </div>

          <app-error-message [error]="error" />

          <div class="form-actions">
            <button type="submit" class="btn btn--primary" [disabled]="loading">
              {{ loading ? 'Signing in…' : 'Sign In' }}
            </button>
          </div>
        </form>

        <p class="mt-2 text-muted" style="font-size:.875rem;">
          No account? <a routerLink="/register">Register</a>
        </p>
      </div>
    </div>
  `,
})
export class LoginComponent {
  private readonly authApi     = inject(AuthApiService);
  private readonly authService = inject(AuthService);
  private readonly router      = inject(Router);

  email    = '';
  password = '';
  loading  = false;
  error: ApiError | null = null;

  onSubmit(): void {
    this.error   = null;
    this.loading = true;

    this.authApi.login({ email: this.email, password: this.password }).subscribe({
      next: () => {
        // BE has set the access_token cookie — sync the AuthService signal before navigating.
        this.authService.syncFromCookie();
        void this.router.navigate(['/']);
      },
      error: (err: HttpErrorResponse) => {
        this.loading = false;
        this.error   = this.extractApiError(err);
      },
    });
  }

  private extractApiError(err: HttpErrorResponse): ApiError {
    const body = err.error;
    if (body && typeof body === 'object' && 'message' in body) {
      return body as ApiError;
    }
    return { status: err.status || 0, error: 'Error', message: 'Network error. Please try again.' };
  }
}
