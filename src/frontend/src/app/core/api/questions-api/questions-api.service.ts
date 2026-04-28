import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import {
  AdminQuestion,
  AdminQuestionsParams,
  PageResponse,
  PublicQuestionsParams,
  PublicQuestionsResponse,
  QuestionPayload,
} from './questions-api.model';

const BASE = environment.apiUrl;

@Injectable({ providedIn: 'root' })
export class QuestionsApiService {
  constructor(private http: HttpClient) {}

  // --- Public ---

  getPublic(params: PublicQuestionsParams): Observable<PublicQuestionsResponse> {
    let httpParams = new HttpParams().set('amount', params.amount);
    if (params.category != null) httpParams = httpParams.set('category', params.category);
    if (params.difficulty)       httpParams = httpParams.set('difficulty', params.difficulty);
    if (params.type)             httpParams = httpParams.set('type', params.type);
    if (params.token)            httpParams = httpParams.set('token', params.token);
    if (params.encode)           httpParams = httpParams.set('encode', params.encode);

    return this.http.get<PublicQuestionsResponse>(`${BASE}/api`, {
      params: httpParams,
      withCredentials: true,
    });
  }

  // --- Admin ---

  getAdminQuestions(params?: AdminQuestionsParams): Observable<PageResponse<AdminQuestion>> {
    let httpParams = new HttpParams();
    if (params?.category != null) httpParams = httpParams.set('category', params.category);
    if (params?.difficulty)       httpParams = httpParams.set('difficulty', params.difficulty);
    if (params?.type)             httpParams = httpParams.set('type', params.type);
    if (params?.q)                httpParams = httpParams.set('q', params.q);
    if (params?.page != null)     httpParams = httpParams.set('page', params.page);
    if (params?.size != null)     httpParams = httpParams.set('size', params.size);
    if (params?.sort)             httpParams = httpParams.set('sort', params.sort);

    return this.http.get<PageResponse<AdminQuestion>>(`${BASE}/admin/questions`, {
      params: httpParams,
      withCredentials: true,
    });
  }

  create(payload: QuestionPayload): Observable<AdminQuestion> {
    return this.http.post<AdminQuestion>(`${BASE}/admin/questions`, payload, {
      withCredentials: true,
    });
  }

  update(id: number, payload: QuestionPayload): Observable<AdminQuestion> {
    return this.http.put<AdminQuestion>(`${BASE}/admin/questions/${id}`, payload, {
      withCredentials: true,
    });
  }

  getAdminQuestionById(id: number): Observable<AdminQuestion> {
    return this.http.get<AdminQuestion>(`${BASE}/admin/questions/${id}`, {
      withCredentials: true,
    });
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${BASE}/admin/questions/${id}`, {
      withCredentials: true,
    });
  }

  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  bulkImport(data: any[]): Observable<{ imported: number; skipped: number; errors: string[] }> {
    return this.http.post<{ imported: number; skipped: number; errors: string[] }>(
      `${BASE}/admin/import`,
      data,
      { withCredentials: true }
    );
  }
}
