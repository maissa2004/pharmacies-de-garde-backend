package tn.pharmaciesdegarde.api.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import tn.pharmaciesdegarde.api.entity.Role
import tn.pharmaciesdegarde.api.repository.PharmacieRepository
import tn.pharmaciesdegarde.api.repository.SignalementPharmacieRepository
import java.time.LocalDateTime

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
    fun confirmer(@PathVariable id: Long): ResponseEntity<Any> {
        val s = signalementRepository.findById(id).orElse(null)
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(mapOf("message" to "Signalement introuvable"))
        if (s.expire || s.invalide)
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(mapOf("message" to "Ce signalement n'est plus valable"))
        s.confirmeLe = LocalDateTime.now()
        signalementRepository.save(s)
        return ResponseEntity.ok(mapOf("message" to "Signalement confirmé"))
    }

    @PostMapping("/{id}/invalider")
    fun invalider(@PathVariable id: Long): ResponseEntity<Any> {
        val s = signalementRepository.findById(id).orElse(null)
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(mapOf("message" to "Signalement introuvable"))
        s.invalide = true
        signalementRepository.save(s)
        return ResponseEntity.ok(mapOf("message" to "Signalement invalidé"))
    }
}