package com.trinadh.quizapp.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Entity
@Table(name = "questions")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private Integer id;

    /** Owner organization. Always set by the server from the logged-in user, never from the request. */
    private Long organizationId;

    /** Username of the creator. Set by the server. */
    private String createdBy;

    @NotBlank(message = "Category is required")
    private String category;

    private String difficultyLevel;

    @NotBlank(message = "Option 1 is required")
    private String option1;

    @NotBlank(message = "Option 2 is required")
    private String option2;

    @NotBlank(message = "Option 3 is required")
    private String option3;

    @NotBlank(message = "Option 4 is required")
    private String option4;

    @NotBlank(message = "Question text is required")
    private String questionTitle;

    @NotBlank(message = "Correct answer is required")
    private String rightAnswer;
}
