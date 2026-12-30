package com.trinadh.quizapp.controller;

import com.trinadh.quizapp.model.CategoryCount;
import com.trinadh.quizapp.model.Question;
import com.trinadh.quizapp.service.QuestionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Question bank. Students have no access at all. Teachers need the MANAGE_QUESTIONS permission
 * (an organization ADMIN always has it).
 */
@RestController
@RequestMapping("/Questions")
@PreAuthorize("hasAuthority('PERM_MANAGE_QUESTIONS')")
public class QuestionController {

    @Autowired
    QuestionService questionService;

    @GetMapping("/allQuestions")
    public ResponseEntity<List<Question>> getAllQuestions() {
        return questionService.getAllQuestions();
    }

    @GetMapping("/category/{category}")
    public List<Question> getQuestionsByCategory(@PathVariable String category) {
        return questionService.getQuestionsByCategory(category);
    }

    @PostMapping("/addQuestions")
    public ResponseEntity<String> addQuestions(@Valid @RequestBody Question question) {
        return questionService.addQuestions(question);
    }

    /** Categories with their question counts (used when creating a quiz). Also needed by quiz creators. */
    @GetMapping("/categories")
    @PreAuthorize("hasAnyAuthority('PERM_MANAGE_QUESTIONS','PERM_CREATE_QUIZ')")
    public List<CategoryCount> getCategories() {
        return questionService.getCategories();
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<String> updateQuestion(@PathVariable Integer id, @Valid @RequestBody Question question) {
        return questionService.updateQuestion(id, question);
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<String> deleteQuestion(@PathVariable Integer id) {
        return questionService.deleteQuestion(id);
    }
}
