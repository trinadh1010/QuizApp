package com.trinadh.quizapp.model;

/** A question category with the number of questions in it (used when creating quizzes). */
public record CategoryCount(String category, Long count) {
}
