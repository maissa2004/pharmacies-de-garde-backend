package tn.pharmaciesdegarde.api.controller

import org.springframework.boot.context.properties.bind.Bindable.mapOf
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.*
import tn.pharmaciesdegarde.api.dto.MedicamentDto
import tn.pharmaciesdegarde.api.dto.PharmacieStockDto
import tn.pharmaciesdegarde.api.entity.*
import tn.pharmaciesdegarde.api.repository.*
import tn.pharmaciesdegarde.api.service.FiabiliteService

data class SignalementRequest(val type: TypeSignalementMedicament)

@RestController
@RequestMapping("/api/medicaments")
class MedicamentController(
    private val medicamentRepository: MedicamentRepository,
    private val stockRepository: StockRepository,
    private val pharmacieRepository: PharmacieRepository,
    private val signalementRepository: SignalementMedicamentRepository,
    private val utilisateurRepository: UtilisateurRepository,
    private val notificationRepository: NotificationRepository,
    private val fiabiliteService: FiabiliteService
) {

    @GetMapping
    fun search(@RequestParam(required = false) q: String?): List<MedicamentDto> {
        val list = if (q.isNullOrBlank()) medicamentRepository.findAll()
        else medicamentRepository.search(q.trim())
        return list.map { it.toDto() }
    }

    // US17 — quantités d'un médicament dans les pharmacies
    @GetMapping("/{id}/pharmacies")
    fun pharmaciesForMedicament(@PathVariable id: Long): ResponseEntity<Any> {
        if (!medicamentRepository.existsById(id))
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(mapOf("message" to "Médicament introuvable"))

        val stocks = stockRepository.findByMedicamentIdAndQuantiteGreaterThan(id, 0)
        val pharmacies = stocks.mapNotNull { s ->
            pharmacieRepository.findById(s.pharmacieId).orElse(null)
        }
        fiabiliteService.appliquer(pharmacies)
        val phMap = pharmacies.associateBy { it.id!! }
        val result = stocks.mapNotNull { s ->
            val p = phMap[s.pharmacieId] ?: return@mapNotNull null
            PharmacieStockDto(
                pharmacieId = p.id!!, pharmacieNom = p.nom,
                ville = p.ville, gouvernorat = p.gouvernorat,
                quantite = s.quantite,
                latitude = p.latitude,
                longitude = p.longitude,
                statut = p.statut.name
            )
        }
        return ResponseEntity.ok(result as Any)
    }

    // US30 — signaler disponibilité / rupture
    @PostMapping("/{id}/pharmacies/{pid}/signalements")
    fun signaler(
        @PathVariable id: Long,
        @PathVariable pid: Long,
        @RequestBody r: SignalementRequest
    ): ResponseEntity<Any> {
        val email = SecurityContextHolder.getContext().authentication?.name
            ?: return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(mapOf("message" to "Non authentifié"))

        val med = medicamentRepository.findById(id).orElse(null)
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(mapOf("message" to "Médicament introuvable"))

        val stock = stockRepository.findByPharmacieIdAndMedicamentId(pid, id)
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(mapOf("message" to "Cette pharmacie n'a pas ce médicament en stock"))

        // Anti-doublon : un signalement dans la dernière heure pour ce user + med + pharmacie
        val recent = signalementRepository
            .findByMedicamentIdAndPharmacieIdOrderByDateDesc(id, pid)
            .firstOrNull {
                it.emailUtilisateur == email &&
                        it.date.isAfter(java.time.LocalDateTime.now().minusHours(1))
            }
        if (recent != null) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(mapOf("message" to "Vous avez déjà signalé ce médicament récemment"))
        }

        val pharmacie = pharmacieRepository.findById(pid).orElse(null)
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(mapOf("message" to "Pharmacie introuvable"))

        signalementRepository.save(
            SignalementMedicament(
                medicament = med,
                pharmacie = pharmacie,
                emailUtilisateur = email,
                type = r.type
            )
        )
        if (r.type == TypeSignalementMedicament.RUPTURE) {
            utilisateurRepository.findByPharmacieId(pid)?.let { pharmacien ->
                notificationRepository.save(
                    Notification(
                        emailUtilisateur = pharmacien.email,
                        message = "Rupture signalée par un utilisateur : ${med.nomCommercial} ${med.dosage ?: ""}".trim(),
                        medicamentId = id,
                        pharmacieId = pid
                    )
                )
            }
        }
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(mapOf("message" to "Signalement enregistré"))
    }

    private fun Medicament.toDto() = MedicamentDto(id!!, nomCommercial, nomGenerique, forme, dosage)
}