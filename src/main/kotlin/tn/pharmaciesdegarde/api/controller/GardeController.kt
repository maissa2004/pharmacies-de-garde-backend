package tn.pharmaciesdegarde.api.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import tn.pharmaciesdegarde.api.dto.GardeRequest
import tn.pharmaciesdegarde.api.entity.Garde
import tn.pharmaciesdegarde.api.repository.GardeRepository
import tn.pharmaciesdegarde.api.repository.PharmacieRepository
import tn.pharmaciesdegarde.api.service.GardeRules
import tn.pharmaciesdegarde.api.service.FiabiliteService


@RestController
@RequestMapping("/api")
class GardeController(
    private val gardeRepository: GardeRepository,
    private val pharmacieRepository: PharmacieRepository,
    private val fiabiliteService: FiabiliteService

) {
    // Planning d'une région
    @GetMapping("/gardes")
    fun getGardes(@RequestParam(required = false) gouvernorat: String?): List<Garde> {
        val gardes = if (gouvernorat.isNullOrBlank()) gardeRepository.findAllByOrderByDateDebut()
        else gardeRepository.findByPharmacieGouvernoratIgnoreCaseOrderByDateDebut(gouvernorat.trim())
        fiabiliteService.appliquer(gardes.map { it.pharmacie })
        return gardes
    }
    @PostMapping("/admin/gardes")
    fun create(@RequestBody r: GardeRequest): ResponseEntity<Any> {
        val pharmacie = pharmacieRepository.findById(r.pharmacieId).orElse(null)
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(mapOf("message" to "Pharmacie introuvable"))

        if (!pharmacie.gouvernorat.equals(r.gouvernorat.trim(), ignoreCase = true))
            return ResponseEntity.badRequest()
                .body(mapOf("message" to "Cette pharmacie n'appartient pas à la région sélectionnée"))

        if (!r.dateFin.isAfter(r.dateDebut))
            return ResponseEntity.badRequest()
                .body(mapOf("message" to "La date de fin doit être postérieure à la date de début"))

        GardeRules.validate(r.type, r.dateDebut, r.dateFin)?.let { message ->
            return ResponseEntity.badRequest().body(mapOf("message" to message))
        }

        if (gardeRepository.existsByPharmacieIdAndDateDebutLessThanAndDateFinGreaterThan(
                pharmacie.id!!, r.dateFin, r.dateDebut))
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(mapOf("message" to "Cette pharmacie a déjà une garde sur cette période"))

        val saved = gardeRepository.save(
            Garde(
                pharmacie = pharmacie,
                dateDebut = r.dateDebut,
                dateFin = r.dateFin,
                type = r.type
            )
        )
        fiabiliteService.appliquer(listOf(saved.pharmacie))
        return ResponseEntity.status(HttpStatus.CREATED).body(saved)
    }


    @PutMapping("/admin/gardes/{id}")
    fun update(@PathVariable id: Long, @RequestBody r: GardeRequest): ResponseEntity<Any> {
        fun refus(status: HttpStatus, message: String): ResponseEntity<Any> =
            ResponseEntity.status(status).body(mapOf("message" to message))

        val garde = gardeRepository.findById(id).orElse(null)
            ?: return refus(HttpStatus.NOT_FOUND, "Garde introuvable")
        val pharmacie = pharmacieRepository.findById(r.pharmacieId).orElse(null)
            ?: return refus(HttpStatus.NOT_FOUND, "Pharmacie introuvable")
        if (!pharmacie.gouvernorat.equals(r.gouvernorat.trim(), ignoreCase = true))
            return refus(HttpStatus.BAD_REQUEST, "Cette pharmacie n'appartient pas à la région sélectionnée")
        if (!r.dateFin.isAfter(r.dateDebut))
            return refus(HttpStatus.BAD_REQUEST, "La date de fin doit être postérieure à la date de début")
        GardeRules.validate(r.type, r.dateDebut, r.dateFin)?.let { return refus(HttpStatus.BAD_REQUEST, it) }
        // on ignore la garde en cours de modification
        if (gardeRepository.existsByPharmacieIdAndDateDebutLessThanAndDateFinGreaterThanAndIdNot(
                r.pharmacieId, r.dateFin, r.dateDebut, id))
            return refus(HttpStatus.CONFLICT, "Cette pharmacie a déjà une garde sur cette période")

        garde.pharmacie = pharmacie
        garde.dateDebut = r.dateDebut
        garde.dateFin = r.dateFin
        garde.type = r.type
        val saved = gardeRepository.save(garde)
        fiabiliteService.appliquer(listOf(saved.pharmacie))
        return ResponseEntity.ok(saved)
    }

    @DeleteMapping("/admin/gardes/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Any> {
        if (!gardeRepository.existsById(id))
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(mapOf("message" to "Cette garde n'existe plus"))
        gardeRepository.deleteById(id)
        return ResponseEntity.noContent().build()
    }
}