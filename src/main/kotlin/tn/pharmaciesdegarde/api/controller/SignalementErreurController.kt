package tn.pharmaciesdegarde.api.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.*
import tn.pharmaciesdegarde.api.entity.*
import tn.pharmaciesdegarde.api.repository.*
import java.time.LocalDateTime

data class ErreurRequest(val type: TypeErreur, val detail: String? = null)

data class ErreurAdminDto(
    val id: Long, val pharmacieNom: String, val type: String, val detail: String?,
    val valeurActuelle: String?, val email: String, val date: LocalDateTime
)

@RestController
@RequestMapping("/api")
class SignalementErreurController(
    private val erreurRepository: SignalementErreurRepository,
    private val pharmacieRepository: PharmacieRepository
) {
    @PostMapping("/pharmacies/{id}/erreurs")
    fun signaler(@PathVariable id: Long, @RequestBody r: ErreurRequest): ResponseEntity<Any> {
        val email = SecurityContextHolder.getContext().authentication!!.name
        if (!pharmacieRepository.existsById(id))
            return reponse(HttpStatus.NOT_FOUND, "Pharmacie introuvable")

        val detail = r.detail?.trim()?.ifBlank { null }
        if (r.type == TypeErreur.AUTRE && detail == null)
            return reponse(HttpStatus.BAD_REQUEST, "Décrivez l'erreur")
        if ((detail?.length ?: 0) > 300)
            return reponse(HttpStatus.BAD_REQUEST, "300 caractères maximum")
        if (erreurRepository.existsByPharmacieIdAndEmailUtilisateurAndTypeAndStatut(
                id, email, r.type, StatutErreur.EN_ATTENTE))
            return reponse(HttpStatus.CONFLICT, "Vous avez déjà signalé cette erreur, elle est en cours d'examen")

        erreurRepository.save(
            SignalementErreur(pharmacieId = id, emailUtilisateur = email, type = r.type, detail = detail)
        )
        return reponse(HttpStatus.CREATED, "Signalement envoyé")
    }

    @GetMapping("/admin/erreurs")
    fun liste(): List<ErreurAdminDto> =
        erreurRepository.findByStatutOrderByDateDesc(StatutErreur.EN_ATTENTE).map { e ->
            val p = pharmacieRepository.findById(e.pharmacieId).orElse(null)
            val actuelle = when (e.type) {
                TypeErreur.NOM -> p?.nom
                TypeErreur.ADRESSE -> p?.adresse
                TypeErreur.TELEPHONE -> p?.telephone
                TypeErreur.HORAIRES -> p?.horaires
                TypeErreur.POSITION -> p?.let { "${it.latitude}, ${it.longitude}" }
                else -> null
            }
            ErreurAdminDto(
                e.id!!, p?.nom ?: "Pharmacie supprimée", e.type.name, e.detail,
                actuelle, e.emailUtilisateur, e.date
            )
        }

    @PostMapping("/admin/erreurs/{id}/{decision}")
    fun decider(@PathVariable id: Long, @PathVariable decision: StatutErreur): ResponseEntity<Any> {
        val e = erreurRepository.findById(id).orElse(null)
            ?: return reponse(HttpStatus.NOT_FOUND, "Signalement introuvable")
        e.statut = decision
        erreurRepository.save(e)
        return reponse(HttpStatus.OK, "Enregistré")
    }

    private fun reponse(status: HttpStatus, message: String): ResponseEntity<Any> =
        ResponseEntity.status(status).body(mapOf("message" to message))
}