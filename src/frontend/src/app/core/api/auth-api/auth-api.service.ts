import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { LoginRequest, LoginResponse, RegisterRequest } from './auth-api.model';

const BASE = environment.apiUrl;

@Injectable({ providedIn: 'root' })
export class AuthApiService {
  constructor(private http: HttpClient) {}

  login(body: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${BASE}/auth/login`, body, {
      withCredentials: true,
    });
  }

  logout(): Observable<void> {
    return this.http.post<void>(`${BASE}/auth/logout`, null, {
      withCredentials: true,
    });
  }

  // The refresh endpoint reads the HttpOnly refresh_token cookie automatically —
  // no body needed. The BE issues a new access_token cookie on success.
  refresh(): Observable<void> {
    return this.http.post<void>(`${BASE}/auth/refresh`, null, {
      withCredentials: true,
    });
  }

  register(body: RegisterRequest): Observable<void> {
    return this.http.post<void>(`${BASE}/auth/register`, body, {
      withCredentials: true,
    });
  }
}
