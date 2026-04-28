// Models for the categories API — mirrors BE DTOs.

export interface Category {
  id: number;
  name: string;
}

export interface CategoryListResponse {
  trivia_categories: Category[];
}

export interface CategoryCount {
  category_id: number;
  category_question_count: {
    total_question_count: number;
    total_easy_question_count: number;
    total_medium_question_count: number;
    total_hard_question_count: number;
  };
}

export interface GlobalCount {
  overall: {
    total_num_of_questions: number;
    total_num_of_pending_questions: number;
    total_num_of_verified_questions: number;
    total_num_of_rejected_questions: number;
    total_num_of_easy_questions?: number;
    total_num_of_medium_questions?: number;
    total_num_of_hard_questions?: number;
    total_num_of_multiple_questions?: number;
    total_num_of_boolean_questions?: number;
  };
  categories: Record<
    string,
    {
      total_question_count: number;
      total_easy_question_count: number;
      total_medium_question_count: number;
      total_hard_question_count: number;
    }
  >;
}
