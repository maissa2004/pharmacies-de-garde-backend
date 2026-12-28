package tn.pharmaciesdegarde.api.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.*
import tn.pharmaciesdegarde.api.entity.*
import tn.pharmaciesdegarde.api.repository.*
import tn.pharmaciesdegarde.api.service.FiabiliteService

@RestController
@RequestMapping("/api/favoris")
class FavoriController(
    private val favoriRepository: FavoriRepository,
    private val pharmacieRepository: PharmacieRepository,
    private val fiabiliteService: FiabiliteService
) {
    private fun email() = SecurityContextHolder.getContext().authentication!!.name

    @GetMapping
    fun liste(): List<Pharmacie> {
        val ids = favoriRepository.findByEmailUtilisateur(email()).map { it.pharmacieId }
        val pharmacies = pharmacieRepository.findAllById(ids)
        fiabiliteService.appliquer(pharmacies)   // statut calculé à cet instant
        return pharmacies
    }

    @PutMapping("/{id}")
    fun ajouter(@PathVariable id: Long): ResponseEntity<Any> {
        if (!pharmacieRepository.existsById(id))
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("message" to "Pharmacie introuvable"))
        if (favoriRepository.findByEmailUtilisateurAndPharmacieId(email(), id) == null)
            favoriRepository.save(Favori(emailUtilisateur = email(), pharmacieId = id))
        return ResponseEntity.ok(mapOf("message" to "Ajoutée à votre rue"))
    }

    @DeleteMapping("/{id}")
    fun retirer(@PathVariable id: Long): ResponseEntity<Any> {
        favoriRepository.findByEmailUtilisateurAndPharmacieId(email(), id)?.let { favoriRepository.delete(it) }
        return ResponseEntity.ok(mapOf("message" to "Retirée de votre rue"))
    }
}