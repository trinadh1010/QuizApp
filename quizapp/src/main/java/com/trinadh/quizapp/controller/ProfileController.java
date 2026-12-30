package com.trinadh.quizapp.controller;

import com.trinadh.quizapp.dto.ProfileRequest;
import com.trinadh.quizapp.dto.ProfileResponse;
import com.trinadh.quizapp.model.TeacherDocumentType;
import com.trinadh.quizapp.service.TeacherProfileService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** A teacher's own profile and certificates. */
@RestController
@RequestMapping("/Profile")
@PreAuthorize("hasRole('TEACHER')")
public class ProfileController {

    @Autowired
    private TeacherProfileService service;

    @GetMapping
    public ProfileResponse mine() {
        return service.mine();
    }

    @PutMapping
    public ProfileResponse update(@Valid @RequestBody ProfileRequest request) {
        return service.update(request);
    }

    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProfileResponse upload(@RequestParam("file") MultipartFile file,
                                  @RequestParam(value = "type", required = false) TeacherDocumentType type,
                                  @RequestParam(value = "title", required = false) String title) {
        return service.addDocument(type, title, file);
    }

    @DeleteMapping("/documents/{id}")
    public ProfileResponse delete(@PathVariable Long id) {
        return service.deleteDocument(id);
    }

    @GetMapping("/documents/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        String[] metadata = new String[2];
        Resource resource = service.loadMine(id, metadata);
        return FileResponses.download(resource, metadata);
    }
}
