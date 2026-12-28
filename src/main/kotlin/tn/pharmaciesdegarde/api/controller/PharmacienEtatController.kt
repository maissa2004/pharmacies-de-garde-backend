package tn.pharmaciesdegarde.api.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.*
import tn.pharmaciesdegarde.api.entity.*
import tn.pharmaciesdegarde.api.repository.*
import tn.pharmaciesdegarde.api.service.FiabiliteService
import java.time.LocalDateTime

data class DeclarationRequest(
    val type: TypeSignalementPharmacie,
    val motif: String? = null,
    val debut: LocalDateTime? = null,   // null = maintenant
    val fin: LocalDateTime
)

data class EtatDto(
    val statut: String,
    val jusqua: LocalDateTime?,
    val finGarde: LocalDateTime?,
    val declarations: List<SignalementPharmacie>
)

@RestController
@RequestMapping("/api/pharmacien/etat")
class PharmacienEtatController(
    private val utilisateurRepository: UtilisateurRepository,
    private val pharmacieRepository: PharmacieRepository,
    private val gardeRepository: GardeRepository,
    private val signalementRepository: SignalementPharmacieRepository,
    private val fiabiliteService: FiabiliteService
) {
    private fun pharmacieId(): Long? {
        val email = SecurityContextHolder.getContext().authentication?.name ?: return null
        val user = utilisateurRepository.findByEmail(email) ?: return null
        return if (user.statut == StatutCompte.VALIDE) user.pharmacieId else null
    }

    private fun reponse(status: HttpStatus, message: String): ResponseEntity<Any> =
        ResponseEntity.status(status).body(mapOf("message" to message))

    private fun sansPharmacie() = reponse(HttpStatus.NOT_FOUND, "Aucune pharmacie associée")

    @GetMapping
    fun etat(): ResponseEntity<Any> {
        val pid = pharmacieId() ?: return sansPharmacie()
        val pharmacie = pharmacieRepository.findById(pid).orElse(null) ?: return sansPharmacie()
        fiabiliteService.appliquer(listOf(pharmacie))
        val now = LocalDateTime.now()
        val finGarde = gardeRepository.findByPharmacieIdOrderByDateDebut(pid)
            .firstOrNull { !it.dateDebut.isAfter(now) && it.dateFin.isAfter(now) }?.dateFin
        return ResponseEntity.ok(
            EtatDto(
                pharmacie.statut.name, pharmacie.statutJusqua, finGarde,
                signalementRepository.findByPharmacieIdAndFinAfterOrderByDebut(pid, now)
            )
        )
    }

    @PostMapping
    fun declarer(@RequestBody r: DeclarationRequest): ResponseEntity<Any> {
        val pid = pharmacieId() ?: return sansPharmacie()
        val now = LocalDateTime.now()
        val debut = r.debut?.takeIf { it.isAfter(now) } ?: now
        if (!r.fin.isAfter(debut))
            return reponse(HttpStatus.BAD_REQUEST, "La fin doit être après le début")
        val maxJours = if (r.type == TypeSignalementPharmacie.OUVERTE) 2L else 60L
        if (r.fin.isAfter(debut.plusDays(maxJours)))
            return reponse(HttpStatus.BAD_REQUEST, "Période trop longue ($maxJours jours maximum)")

        // une déclaration immédiate remplace celle en cours
        if (!debut.isAfter(now)) {
            val enCours = signalementRepository.findByPharmacieIdAndFinAfterOrderByDebut(pid, now)
                .filter { it.debut?.isAfter(now) != true }
            enCours.forEach { it.fin = now }
            signalementRepository.saveAll(enCours)
        }
        signalementRepository.save(
            SignalementPharmacie(
                pharmacieId = pid,
                emailUtilisateur = SecurityContextHolder.getContext().authentication!!.name,
                type = r.type, roleAuteur = Role.PHARMACIEN,
                debut = debut, fin = r.fin, motif = r.motif
            )
        )

        val pendantGarde = r.type == TypeSignalementPharmacie.FERMEE &&
                gardeRepository.existsByPharmacieIdAndDateDebutLessThanAndDateFinGreaterThan(pid, r.fin, debut)
        return reponse(
            HttpStatus.CREATED,
            if (pendantGarde) "Enregistré. Attention : vous êtes de garde pendant cette période, prévenez l'administrateur."
            else "Votre état est enregistré"
        )
    }

    // En cours : on l'arrête maintenant. À venir : on la supprime.
    @DeleteMapping("/{id}")
    fun annuler(@PathVariable id: Long): ResponseEntity<Any> {
        val pid = pharmacieId() ?: return sansPharmacie()
        val d = signalementRepository.findById(id).orElse(null)
        if (d == null || d.pharmacieId != pid || d.fin == null)
            return reponse(HttpStatus.NOT_FOUND, "Déclaration introuvable")
        val now = LocalDateTime.now()
        if (d.debut?.isAfter(now) == true) signalementRepository.delete(d)
        else {
            d.fin = now
            signalementRepository.save(d)
        }
        return reponse(HttpStatus.OK, "C'est annulé")
    }
}