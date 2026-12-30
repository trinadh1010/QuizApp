package com.trinadh.quizapp.controller;

import com.trinadh.quizapp.dto.GroupRequest;
import com.trinadh.quizapp.dto.GroupResponse;
import com.trinadh.quizapp.service.GroupService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Private learning groups of a private tutor. */
@RestController
@RequestMapping("/Groups")
@PreAuthorize("hasRole('TUTOR')")
public class GroupController {

    @Autowired
    private GroupService service;

    @GetMapping
    public List<GroupResponse> mine() {
        return service.myGroups();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GroupResponse create(@Valid @RequestBody GroupRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public GroupResponse update(@PathVariable Long id, @Valid @RequestBody GroupRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/regenerate-code")
    public GroupResponse regenerate(@PathVariable Long id) {
        return service.regenerateCode(id);
    }
}
