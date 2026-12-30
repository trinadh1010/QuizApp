package com.trinadh.quizapp.dao;

import com.trinadh.quizapp.model.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CourseDao extends JpaRepository<Course, Long> {

    List<Course> findByOrganizationIdOrderByNameAsc(Long organizationId);
    Optional<Course> findByIdAndOrganizationId(Long id, Long organizationId);
    boolean existsByOrganizationIdAndNameIgnoreCase(Long organizationId, String name);
    long countByOrganizationId(Long organizationId);

    @Query("select c from Course c join c.teachers t where t.id = :userId and c.organizationId = :orgId order by c.name")
    List<Course> findByTeacher(@Param("userId") Long userId, @Param("orgId") Long orgId);

    @Query("select c from Course c join c.students s where s.id = :userId and c.organizationId = :orgId order by c.name")
    List<Course> findByStudent(@Param("userId") Long userId, @Param("orgId") Long orgId);
}
