package tn.pharmaciesdegarde.api.controller

import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import tn.pharmaciesdegarde.api.entity.AuditLog
import tn.pharmaciesdegarde.api.entity.Role
import tn.pharmaciesdegarde.api.entity.StatutCompte
import tn.pharmaciesdegarde.api.repository.*

data class RegionCountDto(val region: String, val count: Int)

data class AdminStatsDto(
    val totalPharmacies: Int,
    val totalGardes: Int,
    val pharmaciensActifs: Int,
    val signalementsTotal: Int,
    val signalementsConfirmes: Int,
    val signalementsInvalides: Int,
    val gardesParRegion: List<RegionCountDto>
)

@RestController
@RequestMapping("/api/admin")
class AdminStatsController(
    private val pharmacieRepository: PharmacieRepository,
    private val gardeRepository: GardeRepository,
    private val utilisateurRepository: UtilisateurRepository,
    private val signalementPharmacieRepository: SignalementPharmacieRepository,
    private val auditLogRepository: AuditLogRepository
) {
    @GetMapping("/stats")
    fun stats(): AdminStatsDto {
        val pharmacies = pharmacieRepository.findAll()
        val gardes = gardeRepository.findAll()
        val pharmaciensActifs = utilisateurRepository
            .findByRoleAndStatut(Role.PHARMACIEN, StatutCompte.VALIDE).size
        val signalements = signalementPharmacieRepository.findAll()
        val confirmes = signalements.count { it.confirmeLe != null }
        val invalides = signalements.count { it.invalide }

        val parRegion = gardes
            .groupBy { it.pharmacie.gouvernorat }
            .map { (region, list) -> RegionCountDto(region, list.size) }
            .sortedByDescending { it.count }

        return AdminStatsDto(
            totalPharmacies = pharmacies.size,
            totalGardes = gardes.size,
            pharmaciensActifs = pharmaciensActifs,
            signalementsTotal = signalements.size,
            signalementsConfirmes = confirmes,
            signalementsInvalides = invalides,
            gardesParRegion = parRegion
        )
    }

    @GetMapping("/audit")
    fun audit(): List<AuditLog> = auditLogRepository.findTop100ByOrderByDateDesc()

    @GetMapping("/export/gardes", produces = ["text/csv"])
    fun exportGardes(): ResponseEntity<String> {
        val sb = StringBuilder("id,pharmacie,gouvernorat,ville,dateDebut,dateFin,type\n")
        gardeRepository.findAllByOrderByDateDebut().forEach { g ->
            val nom = g.pharmacie.nom.replace(",", " ")
            val gov = g.pharmacie.gouvernorat.replace(",", " ")
            val ville = g.pharmacie.ville.replace(",", " ")
            sb.append("${g.id},$nom,$gov,$ville,${g.dateDebut},${g.dateFin},${g.type}\n")
        }
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"gardes.csv\"")
            .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
            .body(sb.toString())
    }

    @GetMapping("/export/pharmacies", produces = ["text/csv"])
    fun exportPharmacies(): ResponseEntity<String> {
        val sb = StringBuilder("id,nom,adresse,ville,gouvernorat,telephone,latitude,longitude,horaires\n")
        pharmacieRepository.findAll().forEach { p ->
            val nom = p.nom.replace(",", " ")
            val adr = p.adresse.replace(",", " ")
            val ville = p.ville.replace(",", " ")
            val gov = p.gouvernorat.replace(",", " ")
            val hor = (p.horaires ?: "").replace(",", " ")
            sb.append("${p.id},$nom,$adr,$ville,$gov,${p.telephone},${p.latitude},${p.longitude},$hor\n")
        }
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"pharmacies.csv\"")
            .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
            .body(sb.toString())
    }
}
