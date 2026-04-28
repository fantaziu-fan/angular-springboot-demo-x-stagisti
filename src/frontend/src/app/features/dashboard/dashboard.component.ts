import { Component, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { CategoriesApiService } from '../../core/api/categories-api/categories-api.service';
import { ErrorMessageComponent, ApiError } from '../../shared/components/error-message/error-message.component';

interface CategoryRow {
  id: number;
  name: string;
  total: number;
}

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [ErrorMessageComponent, RouterLink],
  template: `
    <div class="page container">
      <div class="page-header">
        <h1>Dashboard</h1>
        <p>Aggregate statistics for the trivia database.</p>
      </div>

      @if (loading) {
        <p class="text-muted">Loading statistics…</p>
      }

      <app-error-message [error]="error" />

      @if (!loading && !error) {
        <!-- Headline stats -->
        <div class="stat-grid">
          <div class="stat-card stat-card--primary">
            <div class="stat-card__label">Total Questions</div>
            <div class="stat-card__value">{{ totalQuestions }}</div>
          </div>
          <div class="stat-card">
            <div class="stat-card__label">Categories</div>
            <div class="stat-card__value">{{ totalCategories }}</div>
          </div>
          <div class="stat-card stat-card--green">
            <div class="stat-card__label">Easy</div>
            <div class="stat-card__value">{{ easyCount }}</div>
          </div>
          <div class="stat-card stat-card--yellow">
            <div class="stat-card__label">Medium</div>
            <div class="stat-card__value">{{ mediumCount }}</div>
          </div>
          <div class="stat-card stat-card--red">
            <div class="stat-card__label">Hard</div>
            <div class="stat-card__value">{{ hardCount }}</div>
          </div>
          <div class="stat-card">
            <div class="stat-card__label">Multiple Choice</div>
            <div class="stat-card__value">{{ multipleCount }}</div>
          </div>
          <div class="stat-card">
            <div class="stat-card__label">True / False</div>
            <div class="stat-card__value">{{ booleanCount }}</div>
          </div>
        </div>

        <!-- Breakdown charts -->
        <div class="two-col">
          <div class="card">
            <div class="section-title">Questions by Difficulty</div>
            <div style="margin-bottom:.75rem;">
              <div class="flex-between mb-1">
                <span class="badge badge--easy">Easy</span>
                <span class="text-sm text-muted">{{ easyCount }}</span>
              </div>
              <div style="height:8px;background:var(--border);border-radius:99px;overflow:hidden;">
                <div [style.width.%]="totalQuestions > 0 ? easyCount * 100 / totalQuestions : 0"
                     style="height:100%;background:var(--success);border-radius:99px;transition:width .4s;"></div>
              </div>
            </div>
            <div style="margin-bottom:.75rem;">
              <div class="flex-between mb-1">
                <span class="badge badge--medium">Medium</span>
                <span class="text-sm text-muted">{{ mediumCount }}</span>
              </div>
              <div style="height:8px;background:var(--border);border-radius:99px;overflow:hidden;">
                <div [style.width.%]="totalQuestions > 0 ? mediumCount * 100 / totalQuestions : 0"
                     style="height:100%;background:var(--warning);border-radius:99px;transition:width .4s;"></div>
              </div>
            </div>
            <div style="margin-bottom:.75rem;">
              <div class="flex-between mb-1">
                <span class="badge badge--hard">Hard</span>
                <span class="text-sm text-muted">{{ hardCount }}</span>
              </div>
              <div style="height:8px;background:var(--border);border-radius:99px;overflow:hidden;">
                <div [style.width.%]="totalQuestions > 0 ? hardCount * 100 / totalQuestions : 0"
                     style="height:100%;background:var(--danger);border-radius:99px;transition:width .4s;"></div>
              </div>
            </div>
          </div>

          <div class="card">
            <div class="section-title">Questions by Type</div>
            <div style="margin-bottom:.75rem;">
              <div class="flex-between mb-1">
                <span class="text-sm">Multiple Choice</span>
                <span class="text-sm text-muted">{{ multipleCount }}</span>
              </div>
              <div style="height:8px;background:var(--border);border-radius:99px;overflow:hidden;">
                <div [style.width.%]="totalQuestions > 0 ? multipleCount * 100 / totalQuestions : 0"
                     style="height:100%;background:var(--primary);border-radius:99px;transition:width .4s;"></div>
              </div>
            </div>
            <div style="margin-bottom:.75rem;">
              <div class="flex-between mb-1">
                <span class="text-sm">True / False</span>
                <span class="text-sm text-muted">{{ booleanCount }}</span>
              </div>
              <div style="height:8px;background:var(--border);border-radius:99px;overflow:hidden;">
                <div [style.width.%]="totalQuestions > 0 ? booleanCount * 100 / totalQuestions : 0"
                     style="height:100%;background:var(--primary);border-radius:99px;transition:width .4s;"></div>
              </div>
            </div>
          </div>
        </div>

        <!-- Categories table -->
        <div class="card">
          <div class="section-title">Top Categories by Question Count</div>
          <div class="table-wrap" style="border:none;box-shadow:none;">
            <table>
              <thead>
                <tr>
                  <th>Category</th>
                  <th class="text-right">Questions</th>
                  <th style="width:220px;">Distribution</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                @for (row of categoryRows; track row.id) {
                  <tr>
                    <td>{{ row.name }}</td>
                    <td class="text-right text-muted text-sm">{{ row.total }}</td>
                    <td>
                      <div style="height:6px;background:var(--border);border-radius:99px;overflow:hidden;">
                        <div [style.width.%]="totalQuestions > 0 ? row.total * 100 / totalQuestions : 0"
                             style="height:100%;background:var(--primary);border-radius:99px;"></div>
                      </div>
                    </td>
                    <td class="td-act">
                      <a class="btn btn--ghost btn--sm" [routerLink]="'/browse'" [queryParams]="{category: row.id}">Browse</a>
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        </div>

        <!-- Quick actions -->
        <div class="mt-3 btn-group">
          <a class="btn btn--primary" routerLink="/browse">Browse all questions</a>
          <a class="btn btn--ghost"   routerLink="/new">+ Add question</a>
          <a class="btn btn--ghost"   routerLink="/explorer">API Explorer</a>
        </div>
      }
    </div>
  `,
})
export class DashboardComponent implements OnInit {
  loading = true;
  error: ApiError | null = null;

  totalQuestions = 0;
  totalCategories = 0;
  easyCount = 0;
  mediumCount = 0;
  hardCount = 0;
  multipleCount = 0;
  booleanCount = 0;
  categoryRows: CategoryRow[] = [];

  constructor(private categoriesApi: CategoriesApiService) {}

  ngOnInit(): void {
    forkJoin({
      list: this.categoriesApi.getAll(),
      global: this.categoriesApi.getGlobalCount(),
    }).subscribe({
      next: ({ list, global }) => {
        this.totalCategories = list.trivia_categories.length;
        this.totalQuestions  = global.overall.total_num_of_questions;
        this.easyCount       = global.overall.total_num_of_easy_questions   ?? 0;
        this.mediumCount     = global.overall.total_num_of_medium_questions ?? 0;
        this.hardCount       = global.overall.total_num_of_hard_questions   ?? 0;
        this.multipleCount   = global.overall.total_num_of_multiple_questions ?? 0;
        this.booleanCount    = global.overall.total_num_of_boolean_questions  ?? 0;

        this.categoryRows = list.trivia_categories
          .map(cat => ({
            id: cat.id,
            name: cat.name,
            total: global.categories[String(cat.id)]?.total_question_count ?? 0,
          }))
          .sort((a, b) => b.total - a.total);

        this.loading = false;
      },
      error: err => {
        this.error = err.error ?? {
          status: err.status,
          error: 'Error',
          message: 'Failed to load statistics',
        };
        this.loading = false;
      },
    });
  }
}
