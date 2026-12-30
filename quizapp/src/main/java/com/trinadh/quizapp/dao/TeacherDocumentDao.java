package com.trinadh.quizapp.dao;

import com.trinadh.quizapp.model.TeacherDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TeacherDocumentDao extends JpaRepository<TeacherDocument, Long> {
    List<TeacherDocument> findByUserIdOrderByUploadedAtDesc(Long userId);
    Optional<TeacherDocument> findByIdAndUserId(Long id, Long userId);
    long countByUserId(Long userId);
}
