import { Component, OnDestroy, OnInit } from '@angular/core';
import { ReactiveFormsModule, FormBuilder, FormArray, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { QuestionsApiService } from '../../core/api/questions-api/questions-api.service';
import { CategoriesApiService } from '../../core/api/categories-api/categories-api.service';
import { Category } from '../../core/api/categories-api/categories-api.model';
import { QuestionType, QuestionDifficulty } from '../../core/api/questions-api/questions-api.model';
import { ErrorMessageComponent, ApiError } from '../../shared/components/error-message/error-message.component';

@Component({
  selector: 'app-editor',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, ErrorMessageComponent],
  template: `
    <div class="page container">
      <div class="page-header">
        <h1>New Question</h1>
        <p><a routerLink="/browse">← Back to browse</a></p>
      </div>

      <div class="form-wrap" style="max-width:760px;">
        <form [formGroup]="form" (ngSubmit)="onSubmit()" novalidate>
          <div class="form-grid">

            <div class="form-field">
              <label for="categoryId">Category <span style="color:var(--danger)">*</span></label>
              @if (loadingCategories) {
                <select id="categoryId" disabled><option>Loading…</option></select>
              } @else {
                <select id="categoryId" formControlName="categoryId">
                  <option [ngValue]="null" disabled>Select a category…</option>
                  @for (cat of categories; track cat.id) {
                    <option [ngValue]="cat.id">{{ cat.name }}</option>
                  }
                </select>
              }
              @if (form.get('categoryId')?.invalid && form.get('categoryId')?.touched) {
                <span class="field-error">Required</span>
              }
            </div>

            <div class="form-field">
              <label for="type">Type <span style="color:var(--danger)">*</span></label>
              <select id="type" formControlName="type">
                <option value="multiple">Multiple Choice</option>
                <option value="boolean">True / False</option>
              </select>
            </div>

            <div class="form-field">
              <label for="difficulty">Difficulty <span style="color:var(--danger)">*</span></label>
              <select id="difficulty" formControlName="difficulty">
                <option value="easy">Easy</option>
                <option value="medium">Medium</option>
                <option value="hard">Hard</option>
              </select>
            </div>

            <div class="form-field form-field--full">
              <label for="question">Question text <span style="color:var(--danger)">*</span></label>
              <textarea id="question" formControlName="question" rows="3"
                placeholder="Enter the full question text…"></textarea>
              @if (form.get('question')?.invalid && form.get('question')?.touched) {
                <span class="field-error">Required (min. 5 chars)</span>
              }
            </div>

            <div class="form-field">
              <label for="correctAnswer">Correct Answer <span style="color:var(--danger)">*</span></label>
              @if (isBoolean) {
                <select id="correctAnswer" formControlName="correctAnswer">
                  <option value="" disabled>Select…</option>
                  <option value="True">True</option>
                  <option value="False">False</option>
                </select>
              } @else {
                <input id="correctAnswer" type="text" formControlName="correctAnswer"
                  placeholder="The correct answer" />
              }
              @if (form.get('correctAnswer')?.invalid && form.get('correctAnswer')?.touched) {
                <span class="field-error">Required</span>
              }
            </div>

            @if (!isBoolean) {
              <div formArrayName="incorrectAnswers">
                @for (ctrl of incorrectAnswers.controls; track $index) {
                  <div class="form-field">
                    <label [for]="'incorrect-' + $index">Incorrect Answer {{ $index + 1 }} <span style="color:var(--danger)">*</span></label>
                    <input
                      [id]="'incorrect-' + $index"
                      type="text"
                      [formControlName]="$index"
                      placeholder="Wrong answer {{ $index + 1 }}"
                    />
                    @if (ctrl.invalid && ctrl.touched) {
                      <span class="field-error">Required</span>
                    }
                  </div>
                }
              </div>
            } @else {
              <p class="text-muted" style="font-size:.875rem;grid-column:1/-1;">
                For True/False questions the incorrect answer is computed automatically.
              </p>
            }

          </div>

          <app-error-message [error]="error" />

          <div class="form-actions">
            <button type="submit" class="btn btn--primary" [disabled]="saving">
              {{ saving ? 'Saving…' : 'Create Question' }}
            </button>
            <button type="button" class="btn btn--ghost" (click)="onCancel()">Cancel</button>
          </div>

        </form>
      </div>
    </div>
  `,
})
export class EditorComponent implements OnInit, OnDestroy {
  categories: Category[] = [];
  loadingCategories = true;
  saving = false;
  error: ApiError | null = null;

  form = this.fb.group({
    categoryId: [null as number | null, Validators.required],
    type: ['multiple' as QuestionType, Validators.required],
    difficulty: ['easy' as QuestionDifficulty, Validators.required],
    question: ['', [Validators.required, Validators.minLength(5)]],
    correctAnswer: ['', Validators.required],
    incorrectAnswers: this.fb.array([
      this.fb.control('', Validators.required),
      this.fb.control('', Validators.required),
      this.fb.control('', Validators.required),
    ]),
  });

  private typeSub?: Subscription;

  constructor(
    private fb: FormBuilder,
    private questionsApi: QuestionsApiService,
    private categoriesApi: CategoriesApiService,
    private router: Router,
  ) {}

  ngOnInit(): void {
    this.categoriesApi.getAll().subscribe({
      next: (res) => {
        this.categories = res.trivia_categories;
        this.loadingCategories = false;
      },
      error: () => {
        this.loadingCategories = false;
      },
    });

    this.typeSub = this.form.get('type')!.valueChanges.subscribe((type) => {
      this.rebuildIncorrectAnswers(type as QuestionType);
      this.form.get('correctAnswer')!.reset('');
    });
  }

  ngOnDestroy(): void {
    this.typeSub?.unsubscribe();
  }

  get incorrectAnswers(): FormArray {
    return this.form.get('incorrectAnswers') as FormArray;
  }

  get isBoolean(): boolean {
    return this.form.get('type')?.value === 'boolean';
  }

  private rebuildIncorrectAnswers(type: QuestionType): void {
    const arr = this.incorrectAnswers;
    while (arr.length) arr.removeAt(0);
    if (type === 'multiple') {
      for (let i = 0; i < 3; i++) {
        arr.push(this.fb.control('', Validators.required));
      }
    }
    // boolean: nessun campo — la risposta errata è calcolata al submit
  }

  onSubmit(): void {
    if (this.form.invalid || this.saving) {
      this.form.markAllAsTouched();
      return;
    }

    this.saving = true;
    this.error = null;

    const v = this.form.value;
    const correctAnswer = v.correctAnswer!;
    const incorrectAnswers: string[] = this.isBoolean
      ? [correctAnswer === 'True' ? 'False' : 'True']
      : (v.incorrectAnswers as string[]);

    this.questionsApi.create({
      categoryId: Number(v.categoryId),
      type: v.type as QuestionType,
      difficulty: v.difficulty as QuestionDifficulty,
      question: v.question!,
      correctAnswer,
      incorrectAnswers,
    }).subscribe({
      next: () => this.router.navigate(['/browse']),
      error: (err) => {
        this.saving = false;
        this.error = err.error ?? { status: err.status ?? 500, error: 'Error', message: 'Errore sconosciuto' };
      },
    });
  }

  onCancel(): void {
    this.router.navigate(['/browse']);
  }
}
