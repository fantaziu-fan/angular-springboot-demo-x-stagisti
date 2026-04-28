import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';

export const routes: Routes = [
  // --- Public routes ---
  {
    path: 'login',
    loadComponent: () =>
      import('./features/backoffice/login.component').then(m => m.LoginComponent),
  },
  {
    path: 'register',
    loadComponent: () =>
      import('./features/backoffice/register.component').then(m => m.RegisterComponent),
  },

  // --- Protected routes (viewer+) ---
  {
    path: '',
    canActivate: [authGuard],
    data: { minRole: 'viewer' },
    loadComponent: () =>
      import('./features/dashboard/dashboard.component').then(m => m.DashboardComponent),
  },
  {
    path: 'browse',
    canActivate: [authGuard],
    data: { minRole: 'viewer' },
    loadComponent: () =>
      import('./features/browse/browse.component').then(m => m.BrowseComponent),
  },
  {
    path: 'browse/:id',
    canActivate: [authGuard],
    data: { minRole: 'viewer' },
    loadComponent: () =>
      import('./features/browse/browse-detail.component').then(m => m.BrowseDetailComponent),
  },
  {
    path: 'explorer',
    canActivate: [authGuard],
    data: { minRole: 'viewer' },
    loadComponent: () =>
      import('./features/explorer/explorer.component').then(m => m.ExplorerComponent),
  },

  // --- Protected routes (editor+) ---
  {
    path: 'new',
    canActivate: [authGuard],
    data: { minRole: 'editor' },
    loadComponent: () =>
      import('./features/editor/editor.component').then(m => m.EditorComponent),
  },

  // --- Protected routes (admin only) ---
  {
    path: 'users',
    canActivate: [authGuard],
    data: { minRole: 'admin' },
    loadComponent: () =>
      import('./features/users/users.component').then(m => m.UsersComponent),
  },

  // --- Fallback ---
  { path: '**', redirectTo: '' },
];
