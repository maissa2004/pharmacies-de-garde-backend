package tn.pharmaciesdegarde.api.repository

import tn.pharmaciesdegarde.api.entity.AlerteMedicament
import tn.pharmaciesdegarde.api.entity.Notification
import org.springframework.data.jpa.repository.JpaRepository

// repository/NotificationRepositories.kt
interface AlerteMedicamentRepository : JpaRepository<AlerteMedicament, Long> {
    fun findByEmailUtilisateurAndMedicamentId(email: String, medicamentId: Long): AlerteMedicament?
    fun findByEmailUtilisateurAndActiveTrue(email: String): List<AlerteMedicament>
    fun findByMedicamentIdAndActiveTrue(medicamentId: Long): List<AlerteMedicament>
}

interface NotificationRepository : JpaRepository<Notification, Long> {
    fun findByEmailUtilisateurOrderByDateDesc(email: String): List<Notification>
}