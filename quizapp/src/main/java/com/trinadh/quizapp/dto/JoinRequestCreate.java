package com.trinadh.quizapp.dto;

import jakarta.validation.constraints.Size;

/** Either a join code, or the id of a job posting. */
public record JoinRequestCreate(@Size(max = 40, message = "Code is too long") String code,
                                Long jobPostingId,
                                @Size(max = 600, message = "Message is too long") String message) {
}
