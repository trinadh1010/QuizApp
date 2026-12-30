package com.trinadh.quizapp.dao;

import com.trinadh.quizapp.model.CategoryCount;
import com.trinadh.quizapp.model.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;


import java.util.List;
import java.util.Optional;

@Repository
public interface Questiondao extends JpaRepository<Question,Integer> {

    // Every query is limited to one organization.
    List<Question> findByOrganizationId(Long organizationId);

    List<Question> findByOrganizationIdAndCategory(Long organizationId, String category);

    Optional<Question> findByIdAndOrganizationId(Integer id, Long organizationId);

    long countByOrganizationId(Long organizationId);

    @Query("select new com.trinadh.quizapp.model.CategoryCount(q.category, count(q)) " +
            "from Question q where q.organizationId = :orgId and q.category is not null " +
            "group by q.category order by q.category")
    List<CategoryCount> findCategoryCounts(@Param("orgId") Long orgId);

    @Query(value = "select * from questions q where q.organization_id = :orgId and q.category = :category " +
            "ORDER BY RANDOM() LIMIT :numQ", nativeQuery = true)
    List<Question> findRandomQuestionsByCategory(@Param("orgId") Long orgId,
                                                 @Param("category") String category,
                                                 @Param("numQ") int numQ);
}
