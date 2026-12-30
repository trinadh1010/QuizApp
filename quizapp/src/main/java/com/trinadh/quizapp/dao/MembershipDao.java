package com.trinadh.quizapp.dao;

import com.trinadh.quizapp.model.Membership;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MembershipDao extends JpaRepository<Membership, Long> {
    List<Membership> findByUserIdOrderByIdAsc(Long userId);
    List<Membership> findByOrganizationId(Long organizationId);
    Optional<Membership> findByUserIdAndOrganizationId(Long userId, Long organizationId);
    boolean existsByUserIdAndOrganizationId(Long userId, Long organizationId);

    @Query("select count(m) from Membership m where m.userId = :userId")
    long countForUser(@Param("userId") Long userId);

    /** Takes a user out of every course of one organization (used when a member is removed). */
    @Modifying
    @Query(value = "delete from course_teachers where user_id = :userId and course_id in "
            + "(select id from courses where organization_id = :orgId)", nativeQuery = true)
    void removeFromCourseTeachers(@Param("userId") Long userId, @Param("orgId") Long orgId);

    @Modifying
    @Query(value = "delete from course_students where user_id = :userId and course_id in "
            + "(select id from courses where organization_id = :orgId)", nativeQuery = true)
    void removeFromCourseStudents(@Param("userId") Long userId, @Param("orgId") Long orgId);
}
