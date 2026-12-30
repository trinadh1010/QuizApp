package com.trinadh.quizapp.controller;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;

/** Sends an uploaded document as a download, never displayed inline by the browser. */
final class FileResponses {

    private FileResponses() {
    }

    static ResponseEntity<Resource> download(Resource resource, String[] metadata) {
        MediaType type = MediaType.APPLICATION_OCTET_STREAM;
        if (metadata[0] != null) {
            try {
                type = MediaType.parseMediaType(metadata[0]);
            } catch (RuntimeException ignored) {
                // keep octet-stream
            }
        }
        String fileName = metadata[1] != null ? metadata[1] : "document";
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(fileName, StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(resource);
    }
}
