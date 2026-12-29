package tn.pharmaciesdegarde.api.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.time.LocalDateTime
import jakarta.persistence.*


// entity/Notifications.kt
@Entity
@Table(name = "alerte_medicament",
    uniqueConstraints = [UniqueConstraint(columnNames = ["email_utilisateur", "medicament_id"])])
class AlerteMedicament(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) val id: Long? = null,
    @Column(name = "email_utilisateur", nullable = false) var emailUtilisateur: String,
    @Column(name = "medicament_id", nullable = false) var medicamentId: Long,
    @Column(nullable = false) var active: Boolean = true
)

@Entity
@Table(name = "notification")
class Notification(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) val id: Long? = null,
    @Column(nullable = false) var emailUtilisateur: String,
    @Column(nullable = false) var message: String,
    @Column(nullable = false) var medicamentId: Long,
    @Column(nullable = false) var pharmacieId: Long,
    @Column(nullable = false) var date: LocalDateTime = LocalDateTime.now(),
    @Column(nullable = false) var lu: Boolean = false
)