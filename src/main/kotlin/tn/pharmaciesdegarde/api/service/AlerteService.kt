package tn.pharmaciesdegarde.api.service

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.event.TransactionalEventListener
import tn.pharmaciesdegarde.api.entity.Notification
import tn.pharmaciesdegarde.api.repository.AlerteMedicamentRepository
import tn.pharmaciesdegarde.api.repository.MedicamentRepository
import tn.pharmaciesdegarde.api.repository.NotificationRepository
import tn.pharmaciesdegarde.api.repository.PharmacieRepository
// service/AlerteService.kt
data class StockReapprovisionne(val medicamentId: Long, val pharmacieId: Long)

@Service
class AlerteService(
    private val alertes: AlerteMedicamentRepository,
    private val notifications: NotificationRepository,
    private val medicaments: MedicamentRepository,
    private val pharmacies: PharmacieRepository
) {
    @TransactionalEventListener   // après validation de l'entrée de stock
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun notifier(e: StockReapprovisionne) {
        val med = medicaments.findById(e.medicamentId).orElse(null) ?: return
        val ph = pharmacies.findById(e.pharmacieId).orElse(null) ?: return
        alertes.findByMedicamentIdAndActiveTrue(e.medicamentId).forEach { a ->
            notifications.save(Notification(
                emailUtilisateur = a.emailUtilisateur,
                message = "${med.nomCommercial} ${med.dosage ?: ""} est disponible à ${ph.nom} (${ph.ville})",
                medicamentId = e.medicamentId,
                pharmacieId = e.pharmacieId
            ))
            a.active = false   // une seule notification par activation
        }
    }
}