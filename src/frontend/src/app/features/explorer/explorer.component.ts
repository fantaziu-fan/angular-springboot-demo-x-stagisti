import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { QuestionsApiService } from '../../core/api/questions-api/questions-api.service';
import { CategoriesApiService } from '../../core/api/categories-api/categories-api.service';
import { TokensApiService } from '../../core/api/tokens-api/tokens-api.service';
import { Category } from '../../core/api/categories-api/categories-api.model';
import { QuestionDifficulty, QuestionType } from '../../core/api/questions-api/questions-api.model';
import { ErrorMessageComponent, ApiError } from '../../shared/components/error-message/error-message.component';

@Component({
  selector: 'app-explorer',
  standalone: true,
  imports: [FormsModule, ErrorMessageComponent],
  template: `
    <div class="page container">
      <div class="page-header">
        <h1>API Explorer</h1>
        <p>Build and fire requests to the <code>/api</code> endpoint and inspect the JSON response.</p>
      </div>

      <div class="explorer-layout">
        <!-- Left: request builder -->
        <div class="form-wrap">
          <div class="section-title">Request Parameters</div>

          <div class="form-field mb-2">
            <label for="exp-amount">Amount <small>(1–50)</small></label>
            <input id="exp-amount" type="number" [(ngModel)]="amount" min="1" max="50" />
          </div>

          <div class="form-field mb-2">
            <label for="exp-category">Category</label>
            <select id="exp-category" [(ngModel)]="categoryId">
              <option [ngValue]="null">Any category</option>
              @for (cat of categories; track cat.id) {
                <option [ngValue]="cat.id">{{ cat.name }}</option>
              }
            </select>
          </div>

          <div class="form-field mb-2">
            <label for="exp-difficulty">Difficulty</label>
            <select id="exp-difficulty" [(ngModel)]="difficulty">
              <option value="">Any</option>
              <option value="easy">Easy</option>
              <option value="medium">Medium</option>
              <option value="hard">Hard</option>
            </select>
          </div>

          <div class="form-field mb-2">
            <label for="exp-type">Type</label>
            <select id="exp-type" [(ngModel)]="type">
              <option value="">Any</option>
              <option value="multiple">Multiple Choice</option>
              <option value="boolean">True / False</option>
            </select>
          </div>

          <!-- Session Token -->
          <div class="section-title mt-2">Session Token</div>
          <div class="explorer-token-row mb-2">
            <input type="text" class="explorer-token-input" [value]="sessionToken || ''" readonly
                   placeholder="No active token" />
            <button class="btn btn--ghost btn--sm" (click)="requestToken()" [disabled]="tokenLoading">Generate</button>
            <button class="btn btn--ghost btn--sm" (click)="resetToken()"  [disabled]="tokenLoading || !sessionToken">Reset</button>
            <button class="btn btn--ghost btn--sm" (click)="clearToken()"  [disabled]="!sessionToken">Clear</button>
          </div>
          @if (tokenMessage) { <p class="text-success mb-1" style="font-size:.85rem">{{ tokenMessage }}</p> }
          @if (tokenError)   { <p class="text-danger  mb-1" style="font-size:.85rem">{{ tokenError }}</p>   }

          <div class="form-actions">
            <button class="btn btn--primary" (click)="fetchQuestions()" [disabled]="loading">
              {{ loading ? 'Loading…' : '▶ Send Request' }}
            </button>
            <button class="btn btn--ghost" (click)="clearResponse()">Clear</button>
          </div>

          @if (requestUrl) {
            <div class="mt-2">
              <small class="text-muted" style="word-break:break-all;font-family:monospace;">{{ requestUrl }}</small>
            </div>
          }

          <app-error-message [error]="fetchError" />
        </div>

        <!-- Right: response -->
        <div>
          <div class="flex-between mb-1">
            <div class="section-title" style="margin:0;">Response</div>
            @if (responseMeta) {
              <div class="text-sm text-muted">{{ responseMeta }}</div>
            }
          </div>
          <pre [class]="'json-output' + (responseJson === null ? ' empty' : '')">{{ responseJson ?? 'Hit "Send Request" to call /api and see the response here.' }}</pre>
        </div>
      </div>
    </div>
  `,
})
export class ExplorerComponent implements OnInit {
  // Categories
  categories: Category[] = [];
  categoriesError: string | null = null;

  // Form params
  amount = 10;
  categoryId: number | null = null;
  difficulty: QuestionDifficulty | '' = '';
  type: QuestionType | '' = '';

  // Session token
  sessionToken = '';
  tokenLoading = false;
  tokenError: string | null = null;
  tokenMessage: string | null = null;

  // API response
  loading = false;
  responseJson: string | null = null;
  responseCode: number | null = null;
  resultCount: number | null = null;
  fetchError: ApiError | null = null;
  requestUrl: string | null = null;
  responseMeta: string | null = null;

  constructor(
    private questionsApi: QuestionsApiService,
    private categoriesApi: CategoriesApiService,
    private tokensApi: TokensApiService,
  ) {}

  ngOnInit(): void {
    this.categoriesApi.getAll().subscribe({
      next: (res) => (this.categories = res.trivia_categories),
      error: () => (this.categoriesError = 'Failed to load categories'),
    });
  }

  fetchQuestions(): void {
    this.loading = true;
    this.responseJson = null;
    this.responseCode = null;
    this.resultCount = null;
    this.fetchError = null;
    this.responseMeta = null;

    const params: { amount: number; category?: number; difficulty?: QuestionDifficulty; type?: QuestionType; token?: string } = {
      amount: this.amount,
    };
    if (this.categoryId != null)  params.category   = this.categoryId;
    if (this.difficulty)          params.difficulty  = this.difficulty as QuestionDifficulty;
    if (this.type)                params.type        = this.type as QuestionType;
    if (this.sessionToken)        params.token       = this.sessionToken;

    const qp = new URLSearchParams({ amount: String(this.amount) });
    if (this.categoryId != null) qp.set('category',   String(this.categoryId));
    if (this.difficulty)         qp.set('difficulty',  this.difficulty);
    if (this.type)               qp.set('type',        this.type);
    if (this.sessionToken)       qp.set('token',       this.sessionToken);
    this.requestUrl = 'GET /api?' + qp.toString();

    const t0 = performance.now();
    this.questionsApi.getPublic(params).subscribe({
      next: (res) => {
        const ms = Math.round(performance.now() - t0);
        this.responseJson = JSON.stringify(res, null, 2);
        this.responseCode = res.response_code;
        this.resultCount = res.results.length;
        this.responseMeta = `${res.response_code} · ${ms} ms · ${res.results.length} result(s)`;
        this.loading = false;
      },
      error: (err) => {
        this.fetchError = err.error ?? {
          status: err.status,
          error: 'Error',
          message: err.message,
        };
        this.loading = false;
      },
    });
  }

  clearResponse(): void {
    this.responseJson = null;
    this.responseMeta = null;
    this.requestUrl = null;
    this.fetchError = null;
  }

  requestToken(): void {
    this.tokenLoading = true;
    this.tokenError = null;
    this.tokenMessage = null;

    this.tokensApi.requestToken().subscribe({
      next: (res) => {
        this.sessionToken = res.token;
        this.tokenMessage = res.response_message;
        this.tokenLoading = false;
      },
      error: () => {
        this.tokenError = 'Failed to generate token';
        this.tokenLoading = false;
      },
    });
  }

  resetToken(): void {
    if (!this.sessionToken) return;
    this.tokenLoading = true;
    this.tokenError = null;
    this.tokenMessage = null;

    this.tokensApi.resetToken(this.sessionToken).subscribe({
      next: (res) => {
        this.sessionToken = res.token;
        this.tokenMessage = res.response_message;
        this.tokenLoading = false;
      },
      error: () => {
        this.tokenError = 'Failed to reset token';
        this.tokenLoading = false;
      },
    });
  }

  clearToken(): void {
    this.sessionToken = '';
    this.tokenMessage = null;
    this.tokenError = null;
  }
}
