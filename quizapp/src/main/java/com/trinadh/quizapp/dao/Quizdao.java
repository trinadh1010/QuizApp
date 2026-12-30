package com.trinadh.quizapp.dao;

import com.trinadh.quizapp.model.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface Quizdao extends JpaRepository<Quiz,Integer> {

    List<Quiz> findByOrganizationId(Long organizationId);

    Optional<Quiz> findByIdAndOrganizationId(Integer id, Long organizationId);

    long countByOrganizationId(Long organizationId);

    long countByOrganizationIdAndCourseId(Long organizationId, Long courseId);

    /** Quizzes a teacher created or that belong to one of the teacher's courses. */
    @Query("select q from Quiz q where q.organizationId = :orgId and (q.createdBy = :username or q.courseId in :courseIds)")
    List<Quiz> findForTeacher(@Param("orgId") Long orgId,
                              @Param("username") String username,
                              @Param("courseIds") Collection<Long> courseIds);

    /** Active quizzes a student may take: quizzes of the student's courses and organization-wide quizzes. */
    @Query("select q from Quiz q where q.organizationId = :orgId and (q.active is null or q.active = true) " +
            "and (q.courseId is null or q.courseId in :courseIds)")
    List<Quiz> findForStudent(@Param("orgId") Long orgId,
                              @Param("courseIds") Collection<Long> courseIds);
}
