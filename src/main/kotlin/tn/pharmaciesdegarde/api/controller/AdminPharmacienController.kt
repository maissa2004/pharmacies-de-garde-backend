package tn.pharmaciesdegarde.api.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import tn.pharmaciesdegarde.api.entity.Role
import tn.pharmaciesdegarde.api.entity.StatutCompte
import tn.pharmaciesdegarde.api.repository.UtilisateurRepository

data class PharmacienDto(
    val id: Long,
    val nom: String,
    val email: String,
    val statut: String,
    val numeroAutorisation: String?,
    val justificatif: String?,
    val motifRefus: String?
)

data class RefusRequest(val motif: String)

@RestController
@RequestMapping("/api/admin/pharmaciens")
class AdminPharmacienController(
    private val utilisateurRepository: UtilisateurRepository
) {

    @GetMapping("/en-attente")
    fun enAttente(): List<PharmacienDto> =
        utilisateurRepository.findByRoleAndStatut(Role.PHARMACIEN, StatutCompte.EN_ATTENTE)
            .map { it.toDto() }

    @GetMapping
    fun tous(): List<PharmacienDto> =
        utilisateurRepository.findAll()
            .filter { it.role == Role.PHARMACIEN }
            .map { it.toDto() }

    @PostMapping("/{id}/valider")
    fun valider(@PathVariable id: Long): ResponseEntity<Any> {
        val user = utilisateurRepository.findById(id).orElse(null)
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("message" to "Pharmacien introuvable"))
        if (user.role != Role.PHARMACIEN)
            return ResponseEntity.badRequest().body(mapOf("message" to "Cet utilisateur n'est pas un pharmacien"))
        if (user.statut != StatutCompte.EN_ATTENTE)
            return ResponseEntity.badRequest().body(mapOf("message" to "Cette demande n'est plus en attente"))

        user.statut = StatutCompte.VALIDE
        user.motifRefus = null
        utilisateurRepository.save(user)
        return ResponseEntity.ok(user.toDto())
    }

    @PostMapping("/{id}/refuser")
    fun refuser(@PathVariable id: Long, @RequestBody r: RefusRequest): ResponseEntity<Any> {
        val motif = r.motif.trim()
        if (motif.isBlank())
            return ResponseEntity.badRequest().body(mapOf("message" to "Le motif de refus est obligatoire"))

        val user = utilisateurRepository.findById(id).orElse(null)
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("message" to "Pharmacien introuvable"))
        if (user.role != Role.PHARMACIEN)
            return ResponseEntity.badRequest().body(mapOf("message" to "Cet utilisateur n'est pas un pharmacien"))
        if (user.statut != StatutCompte.EN_ATTENTE)
            return ResponseEntity.badRequest().body(mapOf("message" to "Cette demande n'est plus en attente"))

        user.statut = StatutCompte.REFUSE
        user.motifRefus = motif
        utilisateurRepository.save(user)
        return ResponseEntity.ok(user.toDto())
    }

    private fun tn.pharmaciesdegarde.api.entity.Utilisateur.toDto() = PharmacienDto(
        id = id!!,
        nom = nom,
        email = email,
        statut = statut.name,
        numeroAutorisation = numeroAutorisation,
        justificatif = justificatif,
        motifRefus = motifRefus
    )
}