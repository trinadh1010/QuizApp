package com.trinadh.quizapp.dao;

import com.trinadh.quizapp.model.QuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface QuizAttemptDao extends JpaRepository<QuizAttempt, Long> {

    List<QuizAttempt> findByOrganizationIdOrderByAttemptedAtDesc(Long organizationId);

    List<QuizAttempt> findByOrganizationIdAndUsernameOrderByAttemptedAtDesc(Long organizationId, String username);

    long countByOrganizationId(Long organizationId);

    long countByOrganizationIdAndQuizId(Long organizationId, Integer quizId);

    /** Results a teacher may see: attempts of quizzes in the teacher's courses or created by the teacher. */
    @Query("select a from QuizAttempt a where a.organizationId = :orgId " +
            "and (a.courseId in :courseIds or a.quizId in :quizIds) order by a.attemptedAt desc")
    List<QuizAttempt> findForTeacher(@Param("orgId") Long orgId,
                                     @Param("courseIds") Collection<Long> courseIds,
                                     @Param("quizIds") Collection<Integer> quizIds);
}
