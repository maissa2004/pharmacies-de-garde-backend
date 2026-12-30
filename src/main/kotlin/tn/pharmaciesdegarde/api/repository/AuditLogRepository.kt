package tn.pharmaciesdegarde.api.repository

import org.springframework.data.jpa.repository.JpaRepository
import tn.pharmaciesdegarde.api.entity.AuditLog

interface AuditLogRepository : JpaRepository<AuditLog, Long> {
    fun findTop100ByOrderByDateDesc(): List<AuditLog>
}
