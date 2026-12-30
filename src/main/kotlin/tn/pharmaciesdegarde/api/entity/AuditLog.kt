package tn.pharmaciesdegarde.api.entity

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "audit_log")
class AuditLog(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(nullable = false) var acteurEmail: String,
    @Column(nullable = false) var action: String,
    @Column(nullable = false) var details: String,
    @Column(nullable = false) var date: LocalDateTime = LocalDateTime.now()
)
