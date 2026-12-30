package com.trinadh.quizapp.controller;

import com.trinadh.quizapp.dto.CourseRequest;
import com.trinadh.quizapp.dto.CourseResponse;
import com.trinadh.quizapp.service.CourseService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/Courses")
public class CourseController {

    @Autowired
    private CourseService service;

    /** Each role gets a different list (all / assigned / enrolled). */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','TUTOR','TEACHER','STUDENT')")
    public List<CourseResponse> list() {
        return service.list();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','TUTOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public CourseResponse create(@Valid @RequestBody CourseRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TUTOR')")
    public CourseResponse update(@PathVariable Long id, @Valid @RequestBody CourseRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TUTOR')")
    public Map<String, String> delete(@PathVariable Long id) {
        service.delete(id);
        return Map.of("message", "Course deleted");
    }
}
