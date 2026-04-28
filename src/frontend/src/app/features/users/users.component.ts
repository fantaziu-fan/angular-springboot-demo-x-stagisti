import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { UsersApiService } from '../../core/api/users-api/users-api.service';
import { UserDto, CreateUserRequest } from '../../core/api/users-api/users-api.model';
import { ErrorMessageComponent, ApiError } from '../../shared/components/error-message/error-message.component';
import {
  DataTableComponent,
  TableColumn,
} from '../../shared/components/data-table/data-table.component';

@Component({
  selector: 'app-users',
  standalone: true,
  imports: [FormsModule, ErrorMessageComponent, DataTableComponent],
  template: `
    <div class="page container">
      <div class="page-header">
        <h1>Users</h1>
        <p>Registered users. Admin access only.</p>
      </div>

      <app-error-message [error]="loadError" />
      <app-data-table [columns]="tableColumns" [rows]="tableRows" [loading]="loading" />

      <!-- Create User -->
      <div class="form-wrap" style="margin-top:2rem;">
        <h3 style="margin-bottom:1rem;">Create User</h3>
        <form (ngSubmit)="createUser()" #createForm="ngForm">
          <div class="form-grid">
            <div class="form-field">
              <label for="new-email">Email</label>
              <input id="new-email" type="email" [(ngModel)]="form.email" name="email" required
                     placeholder="user@example.com" />
            </div>
            <div class="form-field">
              <label for="new-password">Password</label>
              <input id="new-password" type="password" [(ngModel)]="form.password" name="password" required
                     placeholder="••••••••" />
            </div>
            <div class="form-field">
              <label for="new-role">Role</label>
              <select id="new-role" [(ngModel)]="form.role" name="role" required>
                <option value="viewer">Viewer</option>
                <option value="editor">Editor</option>
                <option value="admin">Admin</option>
              </select>
            </div>
          </div>

          <app-error-message [error]="createError" />

          @if (createSuccess) {
            <div class="alert alert--success">User created successfully.</div>
          }

          <div class="form-actions">
            <button type="submit" class="btn btn--primary" [disabled]="creating || createForm.invalid">
              {{ creating ? 'Creating…' : 'Create User' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  `,
})
export class UsersComponent implements OnInit {
  readonly tableColumns: TableColumn[] = [
    { key: 'email',     label: 'Email' },
    { key: 'role',      label: 'Role',       badge: true },
    { key: 'createdAt', label: 'Created At' },
  ];

  users: UserDto[] = [];
  loading = false;
  loadError: ApiError | null = null;

  form: CreateUserRequest = { email: '', password: '', role: 'viewer' };
  creating = false;
  createError: ApiError | null = null;
  createSuccess = false;

  constructor(private usersApi: UsersApiService) {}

  ngOnInit(): void {
    this.loadUsers();
  }

  // Maps UserDto[] to plain records for DataTableComponent.
  // createdAt is pre-formatted here because DataTableComponent has no transform hook —
  // it only resolves dot-paths and applies truncation.
  get tableRows(): Record<string, unknown>[] {
    return this.users.map((u) => ({
      email: u.email,
      role: u.role,
      createdAt: new Date(u.createdAt * 1000).toLocaleString('it-IT', {
        dateStyle: 'medium',
        timeStyle: 'short',
      }),
    }));
  }

  loadUsers(): void {
    this.loading = true;
    this.loadError = null;

    this.usersApi.getAll().subscribe({
      next: (users) => {
        this.users = users;
        this.loading = false;
      },
      error: (err) => {
        this.loadError = err.error ?? {
          status: err.status,
          error: 'Error',
          message: err.message,
        };
        this.loading = false;
      },
    });
  }

  createUser(): void {
    this.creating = true;
    this.createError = null;
    this.createSuccess = false;

    this.usersApi.create({ ...this.form }).subscribe({
      next: () => {
        this.creating = false;
        this.createSuccess = true;
        this.form = { email: '', password: '', role: 'viewer' };
        this.loadUsers();
      },
      error: (err) => {
        this.createError = err.error ?? {
          status: err.status,
          error: 'Error',
          message: err.message,
        };
        this.creating = false;
      },
    });
  }

}
