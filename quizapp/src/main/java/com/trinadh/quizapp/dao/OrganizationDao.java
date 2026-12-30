package com.trinadh.quizapp.dao;

import com.trinadh.quizapp.model.Organization;
import com.trinadh.quizapp.model.OrganizationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrganizationDao extends JpaRepository<Organization, Long> {

    List<Organization> findAllByOrderByCreatedAtDesc();
    List<Organization> findByStatusOrderByCreatedAtDesc(OrganizationStatus status);
    boolean existsByOrgCode(String orgCode);
    java.util.Optional<Organization> findByOrgCodeIgnoreCase(String orgCode);
    boolean existsByOfficialEmailIgnoreCaseAndStatusNot(String officialEmail, OrganizationStatus status);
    boolean existsByOfficialEmailIgnoreCaseAndIdNot(String officialEmail, Long id);
    long countByStatus(OrganizationStatus status);
}
