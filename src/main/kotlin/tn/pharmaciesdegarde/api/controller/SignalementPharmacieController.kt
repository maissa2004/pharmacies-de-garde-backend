package tn.pharmaciesdegarde.api.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.*
import tn.pharmaciesdegarde.api.entity.*
import tn.pharmaciesdegarde.api.repository.*
import java.time.LocalDateTime

data class SignalementPharmacieRequest(val type: TypeSignalementPharmacie)

@RestController
@RequestMapping("/api/pharmacies")
class SignalementPharmacieController(
    private val pharmacieRepository: PharmacieRepository,
    private val utilisateurRepository: UtilisateurRepository,
    private val signalementRepository: SignalementPharmacieRepository,
    private val notificationRepository: NotificationRepository
) {
    @PostMapping("/{id}/signalements")
    fun signaler(@PathVariable id: Long, @RequestBody r: SignalementPharmacieRequest): ResponseEntity<Any> {
        val email = SecurityContextHolder.getContext().authentication!!.name
        val user = utilisateurRepository.findByEmail(email)
            ?: return reponse(HttpStatus.UNAUTHORIZED, "Veuillez vous reconnecter")
        if (!pharmacieRepository.existsById(id))
            return reponse(HttpStatus.NOT_FOUND, "Pharmacie introuvable")

        // même avis dans la dernière heure : refusé ; changer d'avis reste possible
        val dernier = signalementRepository
            .findFirstByPharmacieIdAndEmailUtilisateurOrderByDateDesc(id, email)
        if (dernier != null && dernier.type == r.type && dernier.date.isAfter(LocalDateTime.now().minusHours(1)))
            return reponse(HttpStatus.CONFLICT, "Vous avez déjà envoyé ce signalement récemment")

        // un pharmacien n'est prioritaire que pour sa propre pharmacie
        val role = when {
            user.role == Role.ADMIN -> Role.ADMIN
            user.role == Role.PHARMACIEN && user.pharmacieId == id -> Role.PHARMACIEN
            else -> Role.UTILISATEUR
        }
        signalementRepository.save(
            SignalementPharmacie(pharmacieId = id, emailUtilisateur = email, type = r.type, roleAuteur = role)
        )
        if (r.type == TypeSignalementPharmacie.FERMEE && role == Role.UTILISATEUR) {
            utilisateurRepository.findByPharmacieId(id)?.let { pharmacien ->
                val nomPh = pharmacieRepository.findById(id).orElse(null)?.nom ?: ""
                notificationRepository.save(
                    Notification(
                        emailUtilisateur = pharmacien.email,
                        message = "Un utilisateur a signalé votre pharmacie ($nomPh) comme fermée.",
                        medicamentId = 0L,
                        pharmacieId = id
                    )
                )
            }
        }
        return reponse(HttpStatus.CREATED, "Merci, votre signalement est enregistré")
    }

    private fun reponse(status: HttpStatus, message: String): ResponseEntity<Any> =
        ResponseEntity.status(status).body(mapOf("message" to message))
}