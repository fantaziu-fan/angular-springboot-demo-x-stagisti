import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { QuestionsApiService } from '../../core/api/questions-api/questions-api.service';
import { CategoriesApiService } from '../../core/api/categories-api/categories-api.service';
import {
  AdminQuestion,
  QuestionDifficulty,
  QuestionPayload,
  QuestionType,
} from '../../core/api/questions-api/questions-api.model';
import { Category } from '../../core/api/categories-api/categories-api.model';
import { AuthService } from '../../core/auth/auth.service';
import { ErrorMessageComponent, ApiError } from '../../shared/components/error-message/error-message.component';
import { ConfirmModalComponent } from '../../shared/components/confirm-modal/confirm-modal.component';

@Component({
  selector: 'app-browse-detail',
  standalone: true,
  imports: [FormsModule, RouterLink, ErrorMessageComponent, ConfirmModalComponent],
  template: `
    <div class="page container">

      @if (loading) {
        <p class="text-muted">Loading…</p>
      }

      <app-error-message [error]="error" />

      @if (question && !loading) {
        <!-- Page header -->
        <div class="page-header flex-between">
          <div>
            <h1>Question #{{ question.id }}</h1>
            <p class="text-muted">
              <a routerLink="/browse">← Back to browse</a>
              &nbsp;·&nbsp;{{ question.category.name }}
              &nbsp;·&nbsp;
              <span [class]="'badge badge--' + question.difficulty">{{ question.difficulty }}</span>
              &nbsp;
              <span [class]="'badge badge--' + question.type">{{ question.type }}</span>
            </p>
          </div>
          @if (canDelete) {
            <button class="btn btn--danger btn--sm" (click)="confirmDelete()" [disabled]="deleteLoading">
              {{ deleteLoading ? 'Deleting…' : 'Delete' }}
            </button>
          }
        </div>

        <!-- Success alert -->
        @if (saveSuccess) {
          <div class="alert alert--success">Changes saved successfully.</div>
        }

        <app-error-message [error]="deleteError" />

        <!-- View mode -->
        @if (!isEditing) {
          <div class="card">
            <p>{{ question.question }}</p>
            <ul class="detail-answers">
              <li class="answer-correct">{{ question.correctAnswer }}</li>
              @for (ans of question.incorrectAnswers; track $index) {
                <li class="answer-incorrect">{{ ans }}</li>
              }
            </ul>
            @if (canEdit) {
              <div class="form-actions" style="margin-top:1rem;">
                <button class="btn btn--primary" (click)="toggleEdit()">Edit</button>
              </div>
            }
          </div>
        }

        <!-- Edit mode -->
        @if (isEditing) {
          <div class="form-wrap">
            <form (ngSubmit)="saveEdit()">
              <div class="form-grid">

                <div class="form-field">
                  <label for="edit-category">Category</label>
                  <select id="edit-category" name="editCategoryId" [(ngModel)]="editCategoryId">
                    @for (cat of categories; track cat.id) {
                      <option [ngValue]="cat.id">{{ cat.name }}</option>
                    }
                  </select>
                </div>

                <div class="form-field">
                  <label for="edit-type">Type</label>
                  <select id="edit-type" name="editType" [(ngModel)]="editType">
                    <option value="multiple">Multiple Choice</option>
                    <option value="boolean">True / False</option>
                  </select>
                </div>

                <div class="form-field">
                  <label for="edit-difficulty">Difficulty</label>
                  <select id="edit-difficulty" name="editDifficulty" [(ngModel)]="editDifficulty">
                    <option value="easy">Easy</option>
                    <option value="medium">Medium</option>
                    <option value="hard">Hard</option>
                  </select>
                </div>

                <div class="form-field form-field--full">
                  <label for="edit-question">Question text</label>
                  <textarea id="edit-question" name="editQuestion" [(ngModel)]="editQuestion" rows="3" required></textarea>
                </div>

                <div class="form-field">
                  <label for="edit-correct">Correct Answer</label>
                  <input id="edit-correct" type="text" name="editCorrectAnswer" [(ngModel)]="editCorrectAnswer" required />
                </div>

                <div class="form-field">
                  <label for="edit-inc0">Incorrect Answer 1</label>
                  <input id="edit-inc0" type="text" name="editInc0" [(ngModel)]="editIncorrectAnswers[0]" />
                </div>

                <div class="form-field" [style.opacity]="editType === 'boolean' ? '0.4' : '1'">
                  <label for="edit-inc1">Incorrect Answer 2</label>
                  <input id="edit-inc1" type="text" name="editInc1" [(ngModel)]="editIncorrectAnswers[1]" [disabled]="editType === 'boolean'" />
                </div>

                <div class="form-field" [style.opacity]="editType === 'boolean' ? '0.4' : '1'">
                  <label for="edit-inc2">Incorrect Answer 3</label>
                  <input id="edit-inc2" type="text" name="editInc2" [(ngModel)]="editIncorrectAnswers[2]" [disabled]="editType === 'boolean'" />
                </div>

              </div>

              <app-error-message [error]="saveError" />

              <div class="form-actions">
                <button type="submit" class="btn btn--primary" [disabled]="saveLoading">
                  {{ saveLoading ? 'Saving…' : 'Save changes' }}
                </button>
                <button type="button" class="btn btn--ghost" (click)="toggleEdit()">Cancel</button>
              </div>
            </form>
          </div>
        }
      }

      @if (showDeleteConfirm) {
        <app-confirm-modal
          message="Delete question #{{ questionId }}? This cannot be undone."
          (confirmed)="onDeleteConfirmed($event)"
        />
      }
    </div>
  `,
})
export class BrowseDetailComponent implements OnInit {
  questionId!: number;
  question: AdminQuestion | null = null;
  loading = false;
  error: ApiError | null = null;

  isEditing = false;
  saveLoading = false;
  saveError: ApiError | null = null;
  saveSuccess = false;

  showDeleteConfirm = false;
  deleteLoading = false;
  deleteError: ApiError | null = null;

  categories: Category[] = [];
  editCategoryId = 0;
  editType: QuestionType = 'multiple';
  editDifficulty: QuestionDifficulty = 'easy';
  editQuestion = '';
  editCorrectAnswer = '';
  editIncorrectAnswers: string[] = ['', '', ''];

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private questionsApi: QuestionsApiService,
    private categoriesApi: CategoriesApiService,
    private authService: AuthService,
  ) {}

  get canEdit(): boolean   { return this.authService.hasRole('editor'); }
  get canDelete(): boolean { return this.authService.hasRole('admin'); }

  ngOnInit(): void {
    this.questionId = Number(this.route.snapshot.paramMap.get('id'));
    this.loadQuestion();
  }

  loadQuestion(): void {
    this.loading = true;
    this.error = null;
    this.questionsApi.getAdminQuestionById(this.questionId).subscribe({
      next: (q: AdminQuestion) => {
        this.question = q;
        this.populateForm(q);
        if (this.canEdit) this.loadCategories();
        this.loading = false;
      },
      error: (err) => {
        this.error = err.error ?? { status: err.status, error: 'Error', message: err.message };
        this.loading = false;
      },
    });
  }

  loadCategories(): void {
    this.categoriesApi.getAll().subscribe({
      next: (res) => (this.categories = res.trivia_categories),
      error: () => {},
    });
  }

  populateForm(q: AdminQuestion): void {
    this.editCategoryId       = q.category.id;
    this.editType             = q.type;
    this.editDifficulty       = q.difficulty;
    this.editQuestion         = q.question;
    this.editCorrectAnswer    = q.correctAnswer;
    this.editIncorrectAnswers = [
      q.incorrectAnswers[0] ?? '',
      q.incorrectAnswers[1] ?? '',
      q.incorrectAnswers[2] ?? '',
    ];
  }

  toggleEdit(): void {
    this.isEditing = !this.isEditing;
    this.saveError = null;
    this.saveSuccess = false;
    if (this.isEditing && this.question) this.populateForm(this.question);
  }

  saveEdit(): void {
    if (!this.question) return;
    this.saveLoading = true;
    this.saveError = null;
    this.saveSuccess = false;

    const payload: QuestionPayload = {
      categoryId:       this.editCategoryId,
      type:             this.editType,
      difficulty:       this.editDifficulty,
      question:         this.editQuestion,
      correctAnswer:    this.editCorrectAnswer,
      incorrectAnswers: this.editIncorrectAnswers.filter((a) => a.trim() !== ''),
    };

    this.questionsApi.update(this.questionId, payload).subscribe({
      next: (updated) => {
        this.question    = updated;
        this.isEditing   = false;
        this.saveSuccess = true;
        this.saveLoading = false;
      },
      error: (err) => {
        this.saveError   = err.error ?? { status: err.status, error: 'Error', message: err.message };
        this.saveLoading = false;
      },
    });
  }

  confirmDelete(): void {
    this.deleteError = null;
    this.showDeleteConfirm = true;
  }

  onDeleteConfirmed(confirmed: boolean): void {
    this.showDeleteConfirm = false;
    if (!confirmed) return;
    this.deleteLoading = true;
    this.deleteError = null;
    this.questionsApi.delete(this.questionId).subscribe({
      next: () => this.router.navigate(['/browse']),
      error: (err) => {
        this.deleteError   = err.error ?? { status: err.status, error: 'Error', message: err.message };
        this.deleteLoading = false;
      },
    });
  }
}
