package com.trinadh.quizapp.controller;

import com.trinadh.quizapp.dto.QuizUpdateRequest;
import com.trinadh.quizapp.model.QuestionWrapper;
import com.trinadh.quizapp.model.QuizAttempt;
import com.trinadh.quizapp.model.QuizSummary;
import com.trinadh.quizapp.model.ResponseWrapper;
import com.trinadh.quizapp.service.QuizService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/Quiz")
public class QuizController {

    @Autowired
    QuizService quizService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('PERM_CREATE_QUIZ')")
    public ResponseEntity<String> createQuiz(@RequestParam String category,
                                             @RequestParam int numQ,
                                             @RequestParam String title,
                                             @RequestParam(required = false) Long courseId) {
        return quizService.createQuiz(category, numQ, title, courseId);
    }

    @PutMapping("/update/{id}")
    @PreAuthorize("hasAuthority('PERM_CREATE_QUIZ')")
    public ResponseEntity<String> updateQuiz(@PathVariable Integer id, @Valid @RequestBody QuizUpdateRequest request) {
        return quizService.updateQuiz(id, request);
    }

    /** Only students take quizzes. The questions are sent without the correct answers. */
    @GetMapping("/get/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<QuestionWrapper>> getQuiz(@PathVariable Integer id) {
        return quizService.getQuiz(id);
    }

    @PostMapping("/submit/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Integer> submitQuiz(@PathVariable Integer id, @RequestBody List<ResponseWrapper> responses) {
        return quizService.calculateResult(id, responses);
    }

    /** Role-specific list: admin = all, teacher = own and own courses, student = available quizzes. */
    @GetMapping("/all")
    @PreAuthorize("hasAnyRole('ADMIN','TUTOR','TEACHER','STUDENT')")
    public List<QuizSummary> getAllQuizzes() {
        return quizService.getAllQuizzes();
    }

    @DeleteMapping("/delete/{id}")
    @PreAuthorize("hasAuthority('PERM_DELETE_QUIZ')")
    public ResponseEntity<String> deleteQuiz(@PathVariable Integer id) {
        return quizService.deleteQuiz(id);
    }

    @GetMapping("/attempts/me")
    @PreAuthorize("hasRole('STUDENT')")
    public List<QuizAttempt> myAttempts() {
        return quizService.getMyAttempts();
    }

    @GetMapping("/attempts")
    @PreAuthorize("hasAuthority('PERM_VIEW_RESULTS')")
    public List<QuizAttempt> allAttempts() {
        return quizService.getVisibleAttempts();
    }
}
