package com.trinadh.quizapp.dto;

import jakarta.validation.constraints.Size;

public record ClosePostingRequest(boolean rejectRemaining,
                                  @Size(max = 900, message = "Reason is too long") String reason) {
}
