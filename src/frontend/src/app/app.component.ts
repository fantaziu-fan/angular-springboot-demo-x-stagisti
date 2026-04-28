import { Component, computed } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth/auth.service';
import { AuthApiService } from './core/api/auth-api/auth-api.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <nav class="navbar">
      <a class="navbar__brand" routerLink="/">⚡ OpenTrivia</a>

      <ul class="navbar__links">
        @if (user()) {
          <li><a routerLink="/"        routerLinkActive="active" [routerLinkActiveOptions]="{exact:true}">Dashboard</a></li>
          <li><a routerLink="/browse"  routerLinkActive="active">Browse</a></li>
          @if (canEdit()) {
            <li><a routerLink="/new"   routerLinkActive="active">+ New</a></li>
          }
          <li><a routerLink="/explorer" routerLinkActive="active">Explorer</a></li>
          @if (canAdmin()) {
            <li><a routerLink="/users" routerLinkActive="active">Users</a></li>
          }
        } @else {
          <li><a routerLink="/login"   routerLinkActive="active">Login</a></li>
        }
      </ul>

      @if (user()) {
        <div class="navbar__user">
          <span class="navbar__user-email">{{ user()!.email }}</span>
          <span [class]="'badge badge--' + user()!.role">{{ user()!.role }}</span>
          <button class="btn--logout" (click)="logout()">Logout</button>
        </div>
      }
    </nav>

    <router-outlet />
  `,
})
export class AppComponent {
  readonly user = this.authService.currentUser;
  readonly canEdit  = computed(() => this.authService.hasRole('editor'));
  readonly canAdmin = computed(() => this.authService.hasRole('admin'));

  constructor(
    private authService: AuthService,
    private authApi: AuthApiService,
    private router: Router,
  ) {}

  logout(): void {
    this.authApi.logout().subscribe({
      next: () => {
        this.authService.clearUser();
        this.router.navigate(['/login']);
      },
      error: () => {
        // Clear client state even if the server call fails
        this.authService.clearUser();
        this.router.navigate(['/login']);
      },
    });
  }
}
