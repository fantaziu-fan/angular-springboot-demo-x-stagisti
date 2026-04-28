import { Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-confirm-modal',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="modal-backdrop" (click)="onCancel()">
      <div class="modal" (click)="$event.stopPropagation()">
        <p>{{ message }}</p>
        <div class="modal-actions">
          <button class="btn btn--danger" (click)="onConfirm()">Confirm</button>
          <button class="btn btn--ghost"  (click)="onCancel()">Cancel</button>
        </div>
      </div>
    </div>
  `,
})
export class ConfirmModalComponent {
  @Input() message: string = 'Are you sure you want to proceed?';
  @Output() confirmed = new EventEmitter<boolean>();

  onConfirm(): void {
    this.confirmed.emit(true);
  }

  onCancel(): void {
    this.confirmed.emit(false);
  }
}
