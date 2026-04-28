import { Injectable, signal } from '@angular/core';

export interface CurrentUser {
  sub: string;
  email: string;
  role: string;
}

// Role hierarchy — viewer < editor < admin.
const ROLE_RANK: Record<string, number> = {
  viewer: 1,
  editor: 2,
  admin: 3,
};

@Injectable({ providedIn: 'root' })
export class AuthService {
  // The signal is the single source of truth for the current user state.
  // Components and guards read from here — never from the cookie directly.
  readonly currentUser = signal<CurrentUser | null>(null);

  constructor() {
    // On app init, attempt to restore session from the access_token cookie.
    // The cookie is not HttpOnly, so JS can read it. If parsing fails (expired,
    // malformed), we stay unauthenticated — the interceptor will attempt a refresh
    // on the first protected request.
    const user = this.parseAccessTokenCookie();
    if (user) {
      this.currentUser.set(user);
    }
  }

  setUser(user: CurrentUser): void {
    this.currentUser.set(user);
  }

  clearUser(): void {
    this.currentUser.set(null);
  }

  // Re-reads the access_token cookie and updates the signal.
  // Call this after the BE issues a new cookie (e.g. post-refresh).
  syncFromCookie(): void {
    const user = this.parseAccessTokenCookie();
    this.currentUser.set(user);
  }

  isAuthenticated(): boolean {
    return this.currentUser() !== null;
  }

  // Returns true when the current user's role is >= minRole in the hierarchy.
  hasRole(minRole: string): boolean {
    const user = this.currentUser();
    if (!user) return false;
    const userRank = ROLE_RANK[user.role.toLowerCase()] ?? 0;
    const requiredRank = ROLE_RANK[minRole.toLowerCase()] ?? 0;
    return userRank >= requiredRank;
  }

  // Reads the access_token cookie and decodes the JWT payload.
  // Returns null if the cookie is absent, malformed, or the payload cannot be parsed.
  private parseAccessTokenCookie(): CurrentUser | null {
    const token = this.readCookie('access_token');
    if (!token) return null;
    return this.decodeJwtPayload(token);
  }

  // Decodes the payload section of a JWT without verifying the signature.
  // Verification is the BE's responsibility — we only read the claims.
  private decodeJwtPayload(token: string): CurrentUser | null {
    try {
      const parts = token.split('.');
      if (parts.length !== 3) return null;

      // JWT uses base64url encoding: replace - with + and _ with /,
      // then pad to a multiple of 4 before calling atob.
      let base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
      const remainder = base64.length % 4;
      if (remainder !== 0) {
        base64 += '='.repeat(4 - remainder);
      }

      const json = atob(base64);
      const payload = JSON.parse(json) as Record<string, unknown>;

      const sub   = typeof payload['sub']   === 'string' ? payload['sub']   : null;
      const email = typeof payload['email'] === 'string' ? payload['email'] : null;
      const role  = typeof payload['role']  === 'string' ? payload['role']  : null;

      if (!sub || !email || !role) return null;

      return { sub, email, role };
    } catch {
      return null;
    }
  }

  private readCookie(name: string): string | null {
    const match = document.cookie
      .split('; ')
      .find(row => row.startsWith(`${name}=`));
    return match ? decodeURIComponent(match.split('=')[1]) : null;
  }
}
