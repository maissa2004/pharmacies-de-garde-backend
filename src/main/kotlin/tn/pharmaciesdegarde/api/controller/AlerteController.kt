package tn.pharmaciesdegarde.api.controller

import tn.pharmaciesdegarde.api.entity.AlerteMedicament
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import tn.pharmaciesdegarde.api.repository.AlerteMedicamentRepository
import tn.pharmaciesdegarde.api.repository.MedicamentRepository
import tn.pharmaciesdegarde.api.repository.NotificationRepository
import java.security.Principal

// controller/AlerteController.kt
@RestController
@RequestMapping("/api")
class AlerteController(
    private val alertes: AlerteMedicamentRepository,
    private val notifications: NotificationRepository,
    private val medicaments: MedicamentRepository
) {
    @PostMapping("/alertes/{medicamentId}")
    fun activer(@PathVariable medicamentId: Long, user: Principal): ResponseEntity<Any> {
        if (!medicaments.existsById(medicamentId))
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("message" to "Médicament introuvable"))
        val a = alertes.findByEmailUtilisateurAndMedicamentId(user.name, medicamentId)
            ?: AlerteMedicament(emailUtilisateur = user.name, medicamentId = medicamentId)
        a.active = true
        alertes.save(a)
        return ResponseEntity.ok(mapOf("message" to "Alerte activée"))
    }

    @DeleteMapping("/alertes/{medicamentId}")
    fun desactiver(@PathVariable medicamentId: Long, user: Principal): ResponseEntity<Void> {
        alertes.findByEmailUtilisateurAndMedicamentId(user.name, medicamentId)
            ?.let { it.active = false; alertes.save(it) }
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/alertes")
    fun mesAlertes(user: Principal) =
        alertes.findByEmailUtilisateurAndActiveTrue(user.name).map { it.medicamentId }

    @GetMapping("/notifications")
    fun mesNotifications(user: Principal) =
        notifications.findByEmailUtilisateurOrderByDateDesc(user.name)

    @GetMapping("/notifications/non-lues/count")
    fun countNonLues(user: Principal): Map<String, Long> =
        mapOf("count" to notifications.countByEmailUtilisateurAndLuFalse(user.name))

    @PutMapping("/notifications/lire-tout")
    fun marquerToutesLues(user: Principal): Map<String, Int> =
        mapOf("updated" to notifications.marquerToutesLues(user.name))

    @PutMapping("/notifications/{id}/lire")
    fun marquerLue(@PathVariable id: Long, user: Principal): ResponseEntity<Any> {
        val n = notifications.findById(id).orElse(null)
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("message" to "Notification introuvable"))
        if (n.emailUtilisateur != user.name)
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(mapOf("message" to "Accès refusé"))
        if (!n.lu) {
            n.lu = true
            notifications.save(n)
        }
        return ResponseEntity.ok(mapOf("message" to "Notification marquée comme lue"))
    }
}