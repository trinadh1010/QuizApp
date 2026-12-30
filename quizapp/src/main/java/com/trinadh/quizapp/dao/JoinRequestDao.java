package com.trinadh.quizapp.dao;

import com.trinadh.quizapp.model.JoinRequest;
import com.trinadh.quizapp.model.JoinRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface JoinRequestDao extends JpaRepository<JoinRequest, Long> {
    List<JoinRequest> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<JoinRequest> findByOrganizationIdOrderByCreatedAtDesc(Long organizationId);
    List<JoinRequest> findByOrganizationIdAndStatusOrderByCreatedAtDesc(Long organizationId, JoinRequestStatus status);
    Optional<JoinRequest> findByIdAndOrganizationId(Long id, Long organizationId);
    Optional<JoinRequest> findByIdAndUserId(Long id, Long userId);
    boolean existsByOrganizationIdAndUserIdAndStatus(Long organizationId, Long userId, JoinRequestStatus status);
    boolean existsByOrganizationIdAndUserIdAndStatusIn(Long organizationId, Long userId, Collection<JoinRequestStatus> statuses);
    long countByUserIdAndStatus(Long userId, JoinRequestStatus status);
    long countByOrganizationIdAndStatus(Long organizationId, JoinRequestStatus status);
    Optional<JoinRequest> findFirstByOrganizationIdAndUserIdAndStatusOrderByDecidedAtDesc(
            Long organizationId, Long userId, JoinRequestStatus status);
    List<JoinRequest> findByJobPostingIdAndStatus(Long jobPostingId, JoinRequestStatus status);
    long countByJobPostingIdAndStatus(Long jobPostingId, JoinRequestStatus status);
    long countByJobPostingId(Long jobPostingId);
}
