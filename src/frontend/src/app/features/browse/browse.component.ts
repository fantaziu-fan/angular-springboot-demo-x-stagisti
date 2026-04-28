import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { QuestionsApiService } from '../../core/api/questions-api/questions-api.service';
import { CategoriesApiService } from '../../core/api/categories-api/categories-api.service';
import {
  AdminQuestion,
  AdminQuestionsParams,
  PageResponse,
  QuestionDifficulty,
  QuestionType,
} from '../../core/api/questions-api/questions-api.model';
import { Category } from '../../core/api/categories-api/categories-api.model';
import { AuthService } from '../../core/auth/auth.service';
import { ErrorMessageComponent, ApiError } from '../../shared/components/error-message/error-message.component';
import { DataTableComponent, TableColumn, TableAction } from '../../shared/components/data-table/data-table.component';

@Component({
  selector: 'app-browse',
  standalone: true,
  imports: [FormsModule, ErrorMessageComponent, DataTableComponent, RouterLink],
  template: `
    <div class="page container">
      <div class="page-header flex-between">
        <div>
          <h1>Browse Questions</h1>
          <p>
            {{ totalElements }} question{{ totalElements !== 1 ? 's' : '' }} found
            @if (isFiltered) { <span>(filtered)</span> }
          </p>
        </div>
        @if (canEdit) {
          <a class="btn btn--primary" routerLink="/new">+ New Question</a>
        }
      </div>

      <!-- Filter bar -->
      <div class="filter-bar">
        <label>
          Category
          <select name="filterCategory" [(ngModel)]="filterCategory">
            <option [ngValue]="null">All categories</option>
            @for (cat of categories; track cat.id) {
              <option [ngValue]="cat.id">{{ cat.name }}</option>
            }
          </select>
        </label>

        <label>
          Difficulty
          <select name="filterDifficulty" [(ngModel)]="filterDifficulty">
            <option value="">Any</option>
            <option value="easy">Easy</option>
            <option value="medium">Medium</option>
            <option value="hard">Hard</option>
          </select>
        </label>

        <label>
          Type
          <select name="filterType" [(ngModel)]="filterType">
            <option value="">Any</option>
            <option value="multiple">Multiple Choice</option>
            <option value="boolean">True / False</option>
          </select>
        </label>

        <label>
          Search
          <input type="search" name="filterQ" [(ngModel)]="filterQ" placeholder="Question text…" />
        </label>

        <div style="display:flex;gap:.4rem;align-items:flex-end;">
          <button class="btn btn--primary" (click)="applyFilters()" [disabled]="loading">Filter</button>
          <button class="btn btn--ghost"   (click)="resetFilters()" [disabled]="loading">Clear</button>
        </div>
      </div>

      <!-- Error -->
      <app-error-message [error]="error" />

      <!-- Table -->
      <app-data-table
        [columns]="columns"
        [rows]="questions"
        [loading]="loading"
        [actions]="tableActions"
        [sortField]="sortField"
        [sortDir]="sortDir"
        (sortChange)="onSortChange($event)"
        (actionClick)="onActionClick($event)"
      />

      <!-- Pagination -->
      @if (!loading && totalPages > 1) {
        <div class="pagination">
          <span [class]="page === 0 ? 'disabled' : ''" (click)="page > 0 && goToPage(page - 1)">‹ Prev</span>

          @for (p of pageRange; track p) {
            @if (p === -1) {
              <span class="disabled">…</span>
            } @else {
              <span [class]="p === page ? 'current' : ''" (click)="goToPage(p)">{{ p + 1 }}</span>
            }
          }

          <span [class]="page === totalPages - 1 ? 'disabled' : ''" (click)="page < totalPages - 1 && goToPage(page + 1)">Next ›</span>
          <span class="info">Page {{ page + 1 }} of {{ totalPages }}</span>
        </div>
      }

      <!-- Import (admin only) -->
      @if (canImport) {
        <div class="form-wrap" style="margin-top:2rem;">
          <h3>Import JSON</h3>
          <div class="form-field">
            <label for="import-json">Paste JSON (OTB format)</label>
            <textarea
              id="import-json"
              class="import-textarea"
              name="importJson"
              [(ngModel)]="importJson"
              rows="8"
              placeholder='[{"category_id":9,"type":"multiple","difficulty":"easy","question":"...","correct_answer":"...","incorrect_answers":["...","...","..."]}]'
            ></textarea>
          </div>
          <app-error-message [error]="importError" />
          @if (importResult) {
            <div class="alert alert--success">
              Import complete: {{ importResult.imported }} imported, {{ importResult.skipped }} skipped.
            </div>
          }
          <div class="form-actions">
            <button class="btn btn--primary" (click)="runImport()" [disabled]="importLoading">
              {{ importLoading ? 'Importing…' : 'Import' }}
            </button>
          </div>
        </div>
      }
    </div>
  `,
})
export class BrowseComponent implements OnInit {
  readonly PAGE_SIZE = 20;

  // Filter state
  categories: Category[] = [];
  filterCategory: number | null = null;
  filterDifficulty: QuestionDifficulty | '' = '';
  filterType: QuestionType | '' = '';
  filterQ = '';

  // Table state
  questions: AdminQuestion[] = [];
  totalElements = 0;
  totalPages = 0;
  page = 0;
  loading = false;
  error: ApiError | null = null;

  // Sort state
  sortField = 'id';
  sortDir: 'asc' | 'desc' = 'asc';

  // Snapshot of last-applied filters (drives isFiltered, not the live form)
  private appliedCategory: number | null = null;
  private appliedDifficulty: QuestionDifficulty | '' = '';
  private appliedType: QuestionType | '' = '';
  private appliedQ = '';

  readonly columns: TableColumn[] = [
    { key: 'id',            label: 'ID',         sortable: true },
    { key: 'category.name', label: 'Category',   sortable: true },
    { key: 'difficulty',    label: 'Difficulty', sortable: true, badge: true },
    { key: 'type',          label: 'Type',       sortable: true, badge: true },
    { key: 'question',      label: 'Question',   sortable: true, truncate: 80 },
  ];

  readonly tableActions: TableAction[] = [
    { label: 'Edit', cssClass: 'btn--ghost' },
  ];

  // Import state
  importJson = '';
  importLoading = false;
  importError: ApiError | null = null;
  importResult: { imported: number; skipped: number; errors: string[] } | null = null;

  constructor(
    private questionsApi: QuestionsApiService,
    private categoriesApi: CategoriesApiService,
    private authService: AuthService,
    private router: Router,
  ) {}

  get canEdit(): boolean  { return this.authService.hasRole('editor'); }
  get canImport(): boolean { return this.authService.hasRole('admin'); }

  get isFiltered(): boolean {
    return this.appliedCategory != null || !!this.appliedDifficulty || !!this.appliedType || !!this.appliedQ.trim();
  }

  get pageRange(): number[] {
    const pages: number[] = [];
    for (let p = 0; p < this.totalPages; p++) {
      if (p === 0 || p === this.totalPages - 1 || Math.abs(p - this.page) <= 2) {
        if (pages.length > 0 && p - pages[pages.length - 1] > 1) pages.push(-1);
        pages.push(p);
      }
    }
    return pages;
  }

  ngOnInit(): void {
    this.loadCategories();
    this.loadQuestions();
  }

  loadCategories(): void {
    this.categoriesApi.getAll().subscribe({
      next: (res) => (this.categories = res.trivia_categories),
      error: () => {},
    });
  }

  loadQuestions(): void {
    this.loading = true;
    this.error = null;

    // Snapshot applied state for the isFiltered indicator
    this.appliedCategory   = this.filterCategory;
    this.appliedDifficulty = this.filterDifficulty;
    this.appliedType       = this.filterType;
    this.appliedQ          = this.filterQ;

    const params: AdminQuestionsParams = {
      page: this.page,
      size: this.PAGE_SIZE,
      sort: `${this.sortField},${this.sortDir}`,
    };
    if (this.filterCategory != null) params.category   = this.filterCategory;
    if (this.filterDifficulty)       params.difficulty  = this.filterDifficulty as QuestionDifficulty;
    if (this.filterType)             params.type        = this.filterType as QuestionType;
    if (this.filterQ.trim())         params.q           = this.filterQ.trim();

    this.questionsApi.getAdminQuestions(params).subscribe({
      next: (page: PageResponse<AdminQuestion>) => {
        this.questions     = page.content;
        this.totalElements = page.totalElements;
        this.totalPages    = page.totalPages;
        this.loading = false;
      },
      error: (err) => {
        this.error = err.error ?? { status: err.status, error: 'Error', message: err.message };
        this.loading = false;
      },
    });
  }

  applyFilters(): void {
    this.page = 0;
    this.loadQuestions();
  }

  resetFilters(): void {
    this.filterCategory = null;
    this.filterDifficulty = '';
    this.filterType = '';
    this.filterQ = '';
    this.page = 0;
    this.sortField = 'id';
    this.sortDir = 'asc';
    this.loadQuestions();
  }

  goToPage(p: number): void {
    this.page = p;
    this.loadQuestions();
  }

  onSortChange(event: { field: string; dir: 'asc' | 'desc' }): void {
    this.sortField = event.field;
    this.sortDir   = event.dir;
    this.page = 0;
    this.loadQuestions();
  }

  onActionClick(event: { action: TableAction; row: AdminQuestion }): void {
    this.router.navigate(['/browse', event.row.id]);
  }

  runImport(): void {
    this.importError = null;
    this.importResult = null;

    let parsed: unknown;
    try {
      parsed = JSON.parse(this.importJson);
    } catch {
      this.importError = { status: 400, error: 'Bad Request', message: 'Invalid JSON.' };
      return;
    }

    if (!Array.isArray(parsed)) {
      this.importError = { status: 400, error: 'Bad Request', message: 'JSON must be an array.' };
      return;
    }

    this.importLoading = true;

    this.questionsApi.bulkImport(parsed).subscribe({
      next: (result) => {
        this.importResult = result;
        this.importLoading = false;
        this.importJson = '';
        this.page = 0;
        this.loadQuestions();
      },
      error: (err) => {
        this.importError = err.error ?? { status: err.status, error: 'Error', message: err.message };
        this.importLoading = false;
      },
    });
  }
}
