import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { CreateUserRequest, UserDto } from './users-api.model';

const BASE = environment.apiUrl;

@Injectable({ providedIn: 'root' })
export class UsersApiService {
  constructor(private http: HttpClient) {}

  getAll(): Observable<UserDto[]> {
    return this.http.get<UserDto[]>(`${BASE}/admin/users`, {
      withCredentials: true,
    });
  }

  create(body: CreateUserRequest): Observable<UserDto> {
    return this.http.post<UserDto>(`${BASE}/admin/users`, body, {
      withCredentials: true,
    });
  }
}
