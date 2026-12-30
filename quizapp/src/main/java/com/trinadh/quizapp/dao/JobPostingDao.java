package com.trinadh.quizapp.dao;

import com.trinadh.quizapp.model.JobPosting;
import com.trinadh.quizapp.model.JobPostingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JobPostingDao extends JpaRepository<JobPosting, Long> {
    List<JobPosting> findByOrganizationIdOrderByCreatedAtDesc(Long organizationId);
    Optional<JobPosting> findByIdAndOrganizationId(Long id, Long organizationId);
    List<JobPosting> findByStatusOrderByCreatedAtDesc(JobPostingStatus status);
    long countByOrganizationIdAndStatus(Long organizationId, JobPostingStatus status);
}
