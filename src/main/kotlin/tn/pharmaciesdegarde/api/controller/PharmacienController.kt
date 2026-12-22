package tn.pharmaciesdegarde.api.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.*
import tn.pharmaciesdegarde.api.dto.PharmacieUpdateRequest
import tn.pharmaciesdegarde.api.entity.Pharmacie
import tn.pharmaciesdegarde.api.entity.Role
import tn.pharmaciesdegarde.api.repository.GardeRepository
import tn.pharmaciesdegarde.api.repository.PharmacieRepository
import tn.pharmaciesdegarde.api.repository.UtilisateurRepository

data class PharmacieLieeDto(
    val id: Long,
    val nom: String,
    val adresse: String,
    val ville: String,
    val gouvernorat: String,
    val latitude: Double,
    val longitude: Double,
    val telephone: String,
    val photo: String? = null,
    val horaires: String? = null
)

@RestController
@RequestMapping("/api/pharmacien")
class PharmacienController(
    private val utilisateurRepository: UtilisateurRepository,
    private val pharmacieRepository: PharmacieRepository,
    private val gardeRepository: GardeRepository
) {

    private fun currentEmail(): String? =
        SecurityContextHolder.getContext().authentication?.name

    private fun currentPharmacien() =
        currentEmail()?.let { utilisateurRepository.findByEmail(it) }

    // ─── B+2 : Voir ma pharmacie ───
    @GetMapping("/ma-pharmacie")
    fun maPharmacie(): ResponseEntity<Any> {
        val user = currentPharmacien()
            ?: return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(mapOf("message" to "Non authentifié"))
        val pid = user.pharmacieId
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(mapOf("message" to "Aucune pharmacie associée à votre compte"))
        val pharmacie = pharmacieRepository.findById(pid).orElse(null)
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("message" to "Pharmacie introuvable"))
        return ResponseEntity.ok(pharmacie.toDto())
    }

    // ─── B+3 : Modifier ma pharmacie ───
    @PutMapping("/ma-pharmacie")
    fun updateMaPharmacie(@RequestBody r: PharmacieUpdateRequest): ResponseEntity<Any> {
        val user = currentPharmacien()
            ?: return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(mapOf("message" to "Non authentifié"))
        val pid = user.pharmacieId
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(mapOf("message" to "Aucune pharmacie associée"))

        val pharmacie = pharmacieRepository.findById(pid).orElse(null)
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("message" to "Pharmacie introuvable"))

        val nom = r.nom.trim()
        val adresse = r.adresse.trim()
        val telephone = r.telephone.trim()
        if (nom.isBlank() || adresse.isBlank() || telephone.isBlank())
            return ResponseEntity.badRequest().body(mapOf("message" to "Tous les champs sont obligatoires"))
        if (!telephone.matches(Regex("^(\\+216)?[0-9 ]{8,12}$")))
            return ResponseEntity.badRequest().body(mapOf("message" to "Numéro de téléphone invalide"))
        if (pharmacieRepository.existsByNomIgnoreCaseAndAdresseIgnoreCaseAndIdNot(nom, adresse, pid))
            return ResponseEntity.status(HttpStatus.CONFLICT).body(mapOf("message" to "Cette pharmacie existe déjà"))

        pharmacie.nom = nom
        pharmacie.adresse = adresse
        pharmacie.telephone = telephone
        r.horaires?.trim()?.ifBlank { null }?.let { pharmacie.horaires = it }
        r.photo?.trim()?.ifBlank { null }?.let { pharmacie.photo = it }
        return ResponseEntity.ok(pharmacieRepository.save(pharmacie).toDto())
    }

    // ─── B+4 : Mes gardes ───
    @GetMapping("/mes-gardes")
    fun mesGardes(): ResponseEntity<Any> {
        val user = currentPharmacien()
            ?: return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(mapOf("message" to "Non authentifié"))
        val pid = user.pharmacieId
            ?: return ResponseEntity.ok(emptyList<Any>())
        val gardes = gardeRepository.findByPharmacieIdOrderByDateDebut(pid)
        return ResponseEntity.ok(gardes)
    }

    private fun Pharmacie.toDto() = PharmacieLieeDto(
        id = id!!, nom = nom, adresse = adresse, ville = ville, gouvernorat = gouvernorat,
        latitude = latitude, longitude = longitude, telephone = telephone,
        photo = photo, horaires = horaires
    )
}