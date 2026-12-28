package tn.pharmaciesdegarde.api.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import tn.pharmaciesdegarde.api.entity.Role
import tn.pharmaciesdegarde.api.repository.PharmacieRepository
import tn.pharmaciesdegarde.api.repository.SignalementPharmacieRepository
import java.time.LocalDateTime

import org.springframework.transaction.annotation.Transactional
import tn.pharmaciesdegarde.api.entity.SignalementPharmacie
data class SignalementAdminDto(
    val id: Long,
    val pharmacieNom: String,
    val email: String,
    val role: String,
    val type: String,
    val date: LocalDateTime,
    val suspect: Boolean,
    val invalide: Boolean,
    val confirme: Boolean
)

// /api/admin/** est déjà réservé à l'ADMIN dans SpringConfig
@RestController
@RequestMapping("/api/admin/signalements")
class AdminSignalementController(
    private val signalementRepository: SignalementPharmacieRepository,
    private val pharmacieRepository: PharmacieRepository
) {
    @GetMapping
    fun liste(): List<SignalementAdminDto> {
        val actifs = signalementRepository.findByExpireFalseOrderByDateDesc()
            .filter { it.roleAuteur != Role.ADMIN }
        val noms = pharmacieRepository.findAllById(actifs.map { it.pharmacieId }.distinct())
            .associate { it.id to it.nom }
        // suspect : la pharmacie a des avis « Ouverte » et « Fermée » en même temps
        val contredites = actifs.filter { !it.invalide }.groupBy { it.pharmacieId }
            .filterValues { l -> l.map { it.type }.distinct().size > 1 }.keys

        return actifs.map {
            SignalementAdminDto(
                id = it.id!!, pharmacieNom = noms[it.pharmacieId] ?: "Pharmacie supprimée",
                email = it.emailUtilisateur, role = it.roleAuteur.name, type = it.type.name,
                date = it.date, suspect = it.pharmacieId in contredites, invalide = it.invalide,
                confirme = it.confirmeLe != null && !it.invalide
            )
        }
    }

    @PostMapping("/{id}/confirmer")
    @Transactional
    fun confirmer(@PathVariable id: Long): ResponseEntity<Any> {
        val s = signalementRepository.findById(id).orElse(null)
            ?: return reponse(HttpStatus.NOT_FOUND, "Signalement introuvable")
        val now = LocalDateTime.now()
        if (s.expire || s.invalide)
            return reponse(HttpStatus.CONFLICT, "Ce signalement n'est plus valable")
        if (s.debut?.isAfter(now) == true)
            return reponse(HttpStatus.CONFLICT, "Cette déclaration n'a pas encore commencé")

        s.confirmeLe = now
        val contraires = avisUtilisateurs(s.pharmacieId)
            .filter { it.type != s.type && !it.invalide }
        contraires.forEach { it.invalide = true }

        signalementRepository.saveAll(contraires + s)
        return reponse(HttpStatus.OK, "Signalement confirmé")
    }

    @PostMapping("/{id}/invalider")
    @Transactional
    fun invalider(@PathVariable id: Long): ResponseEntity<Any> {
        val s = signalementRepository.findById(id).orElse(null)
            ?: return reponse(HttpStatus.NOT_FOUND, "Signalement introuvable")
        if (s.invalide)
            return reponse(HttpStatus.CONFLICT, "Ce signalement est déjà invalidé")

        s.invalide = true
        val now = LocalDateTime.now()
        // pas de cascade pour un signalement expiré ou une déclaration future
        val contraires =
            if (s.expire || s.debut?.isAfter(now) == true) emptyList()
            else avisUtilisateurs(s.pharmacieId)
                .distinctBy { it.emailUtilisateur }   // seulement le dernier avis de chacun
                .filter { it.type != s.type && !it.invalide }
        contraires.forEach { it.confirmeLe = now }

        signalementRepository.saveAll(contraires + s)
        return reponse(HttpStatus.OK, "Signalement invalidé")
    }

    // avis non expirés des utilisateurs, du plus récent au plus ancien
    private fun avisUtilisateurs(pharmacieId: Long): List<SignalementPharmacie> =
        signalementRepository.findByExpireFalseOrderByDateDesc()
            .filter { it.pharmacieId == pharmacieId && it.roleAuteur == Role.UTILISATEUR }

    private fun reponse(status: HttpStatus, message: String): ResponseEntity<Any> =
        ResponseEntity.status(status).body(mapOf("message" to message))
}