import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { CategoryCount, CategoryListResponse, GlobalCount } from './categories-api.model';

const BASE = environment.apiUrl;

@Injectable({ providedIn: 'root' })
export class CategoriesApiService {
  constructor(private http: HttpClient) {}

  getAll(): Observable<CategoryListResponse> {
    return this.http.get<CategoryListResponse>(`${BASE}/api_category`, {
      withCredentials: true,
    });
  }

  getCountByCategory(categoryId: number): Observable<CategoryCount> {
    const params = new HttpParams().set('category', categoryId);
    return this.http.get<CategoryCount>(`${BASE}/api_count`, {
      params,
      withCredentials: true,
    });
  }

  getGlobalCount(): Observable<GlobalCount> {
    return this.http.get<GlobalCount>(`${BASE}/api_count_global`, {
      withCredentials: true,
    });
  }
}
