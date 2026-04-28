import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';

// Shape mirrors the GlobalExceptionHandler error response from the BE.
export interface ApiError {
  status: number;
  error: string;
  message: string;
}

@Component({
  selector: 'app-error-message',
  standalone: true,
  imports: [CommonModule],
  template: `
    @if (error) {
      <div class="error-message" role="alert">
        <span class="error-status">[{{ error.status }}]</span>
        <span class="error-text">{{ error.message }}</span>
      </div>
    }
  `,
})
export class ErrorMessageComponent {
  @Input() error: ApiError | null = null;
}
