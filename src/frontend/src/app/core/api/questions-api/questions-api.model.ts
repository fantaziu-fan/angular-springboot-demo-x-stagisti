// Models for the questions API — mirrors BE DTOs.

// Spring Page<T> wrapper — matches the JSON shape returned by paginated BE endpoints.
export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number; // zero-based current page index
  size: number;
}

export type QuestionType = 'multiple' | 'boolean';
export type QuestionDifficulty = 'easy' | 'medium' | 'hard';

// Public API (GET /api) response — Open Trivia DB format.
export interface PublicQuestionsResponse {
  response_code: number;
  results: PublicQuestion[];
}

export interface PublicQuestion {
  category: string;
  type: QuestionType;
  difficulty: QuestionDifficulty;
  question: string;
  correct_answer: string;
  incorrect_answers: string[];
}

// Params for GET /api
export interface PublicQuestionsParams {
  amount: number;
  category?: number;
  difficulty?: QuestionDifficulty;
  type?: QuestionType;
  token?: string;
  encode?: string;
}

// Admin question model (GET /admin/questions, POST/PUT /admin/questions)
export interface AdminQuestion {
  id: number;
  category: { id: number; name: string };
  type: QuestionType;
  difficulty: QuestionDifficulty;
  question: string;
  correctAnswer: string;
  incorrectAnswers: string[];
}

// Params for GET /admin/questions
export interface AdminQuestionsParams {
  category?: number;
  difficulty?: QuestionDifficulty;
  type?: QuestionType;
  q?: string;
  page?: number;
  size?: number;
  sort?: string; // Spring Pageable format: "field,direction" e.g. "id,asc"
}

// Body for POST/PUT /admin/questions
export interface QuestionPayload {
  categoryId: number;
  type: QuestionType;
  difficulty: QuestionDifficulty;
  question: string;
  correctAnswer: string;
  incorrectAnswers: string[];
}
