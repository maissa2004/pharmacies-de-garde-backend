package tn.pharmaciesdegarde.api.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.transaction.annotation.Transactional
import tn.pharmaciesdegarde.api.entity.AlerteMedicament
import tn.pharmaciesdegarde.api.entity.Notification

// repository/NotificationRepositories.kt
interface AlerteMedicamentRepository : JpaRepository<AlerteMedicament, Long> {
    fun findByEmailUtilisateurAndMedicamentId(email: String, medicamentId: Long): AlerteMedicament?
    fun findByEmailUtilisateurAndActiveTrue(email: String): List<AlerteMedicament>
    fun findByMedicamentIdAndActiveTrue(medicamentId: Long): List<AlerteMedicament>
}

interface NotificationRepository : JpaRepository<Notification, Long> {
    fun findByEmailUtilisateurOrderByDateDesc(email: String): List<Notification>
    fun countByEmailUtilisateurAndLuFalse(email: String): Long

    @Modifying
    @Transactional
    @Query("UPDATE Notification n SET n.lu = true WHERE n.emailUtilisateur = :email AND n.lu = false")
    fun marquerToutesLues(email: String): Int
}