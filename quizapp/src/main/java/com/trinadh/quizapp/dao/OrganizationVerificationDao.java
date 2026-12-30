package com.trinadh.quizapp.dao;

import com.trinadh.quizapp.model.OrganizationVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrganizationVerificationDao extends JpaRepository<OrganizationVerification, Long> {

    Optional<OrganizationVerification> findFirstByOrganizationIdOrderBySubmittedAtDesc(Long organizationId);
}
