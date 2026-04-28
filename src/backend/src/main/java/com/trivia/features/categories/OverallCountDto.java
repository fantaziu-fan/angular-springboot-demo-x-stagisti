package com.trivia.features.categories;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The "overall" block in GlobalCountResponse.
 *
 * Contains the total count across all categories.
 * (The original OTB API also has pending/verified/rejected — those fields
 * don't apply to this implementation and are omitted.)
 */
public record OverallCountDto(
        @JsonProperty("total_num_of_questions")           long totalNumOfQuestions,
        @JsonProperty("total_num_of_easy_questions")      long totalNumOfEasyQuestions,
        @JsonProperty("total_num_of_medium_questions")    long totalNumOfMediumQuestions,
        @JsonProperty("total_num_of_hard_questions")      long totalNumOfHardQuestions,
        @JsonProperty("total_num_of_multiple_questions")  long totalNumOfMultipleQuestions,
        @JsonProperty("total_num_of_boolean_questions")   long totalNumOfBooleanQuestions
) {}
