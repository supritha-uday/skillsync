package com.skillsync.repository;

import com.skillsync.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    // Add query methods if you need filtering by user, actor or date range
}
