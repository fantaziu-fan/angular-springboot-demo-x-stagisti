import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { TokenResponse } from './tokens-api.model';

const BASE = environment.apiUrl;

@Injectable({ providedIn: 'root' })
export class TokensApiService {
  constructor(private http: HttpClient) {}

  requestToken(): Observable<TokenResponse> {
    const params = new HttpParams().set('command', 'request');
    return this.http.get<TokenResponse>(`${BASE}/api_token`, {
      params,
      withCredentials: true,
    });
  }

  resetToken(token: string): Observable<TokenResponse> {
    const params = new HttpParams().set('command', 'reset').set('token', token);
    return this.http.get<TokenResponse>(`${BASE}/api_token`, {
      params,
      withCredentials: true,
    });
  }
}
