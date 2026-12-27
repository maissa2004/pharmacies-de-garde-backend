package tn.pharmaciesdegarde.api.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.*
import tn.pharmaciesdegarde.api.entity.*
import tn.pharmaciesdegarde.api.repository.PharmacieRepository
import tn.pharmaciesdegarde.api.repository.SignalementPharmacieRepository
import tn.pharmaciesdegarde.api.service.FiabiliteService

data class StatutRequest(val type: TypeSignalementPharmacie)

@RestController
@RequestMapping("/api/admin/pharmacies")
class AdminStatutController(
    private val pharmacieRepository: PharmacieRepository,
    private val signalementRepository: SignalementPharmacieRepository,
    private val fiabiliteService: FiabiliteService

) {
    @PostMapping("/{id}/statut")
    fun confirmer(@PathVariable id: Long, @RequestBody r: StatutRequest): ResponseEntity<Any> {
        if (!pharmacieRepository.existsById(id))
            return ResponseEntity.notFound().build()

        val email = SecurityContextHolder.getContext().authentication!!.name
        signalementRepository.save(
            SignalementPharmacie(
                pharmacieId = id, emailUtilisateur = email,
                type = r.type, roleAuteur = Role.ADMIN
            )
        )
        return ResponseEntity.status(HttpStatus.CREATED).build()
    }
    @GetMapping("/pharmacies")
    fun getPharmacies(@RequestParam(required = false) ville: String?): List<Pharmacie> {
        val list = if (ville.isNullOrBlank()) pharmacieRepository.findAll()
        else pharmacieRepository.findByVille(ville)
        fiabiliteService.appliquer(list)
        return list
    }

    @GetMapping("/pharmacies/{id}")
    fun getById(@PathVariable id: Long): ResponseEntity<Any> {
        val p = pharmacieRepository.findById(id).orElse(null)
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(mapOf("message" to "Pharmacie introuvable"))
        fiabiliteService.appliquer(listOf(p))
        return ResponseEntity.ok(p)
    }
}