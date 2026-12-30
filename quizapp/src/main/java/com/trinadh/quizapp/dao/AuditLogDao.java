package com.trinadh.quizapp.dao;

import com.trinadh.quizapp.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogDao extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findTop200ByOrderByCreatedAtDesc();
    List<AuditLog> findTop100ByOrganizationIdOrderByCreatedAtDesc(Long organizationId);
}
