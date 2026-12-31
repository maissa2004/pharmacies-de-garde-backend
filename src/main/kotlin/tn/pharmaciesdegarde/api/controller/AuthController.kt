package tn.pharmaciesdegarde.api.controller

import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.security.Principal
import tn.pharmaciesdegarde.api.config.JwtService
import tn.pharmaciesdegarde.api.entity.Role
import tn.pharmaciesdegarde.api.entity.StatutCompte
import tn.pharmaciesdegarde.api.entity.Utilisateur
import tn.pharmaciesdegarde.api.repository.UtilisateurRepository

data class LoginRequest(val email: String, val password: String)
data class LoginResponse(val token: String, val email: String, val nom: String, val role: String)
data class UpdateProfileRequest(
    val nom: String? = null,
    val ancienMotDePasse: String? = null,
    val nouveauMotDePasse: String? = null
)
data class UserProfileResponse(val email: String, val nom: String, val role: String)
data class RegisterRequest(val nom: String, val email: String, val password: String)
data class RegisterPharmacienRequest(
    val nom: String,
    val email: String,
    val password: String,
    val numeroAutorisation: String,
    val justificatif: String?
)

private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val utilisateurRepository: UtilisateurRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtService: JwtService
) {

    @PostMapping("/login")
    fun login(@RequestBody request: LoginRequest): ResponseEntity<Any> {
        val user = utilisateurRepository.findByEmail(request.email.trim().lowercase())
        if (user == null || !passwordEncoder.matches(request.password, user.passwordHash)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(mapOf("message" to "Email ou mot de passe incorrect"))
        }

        // Blocage pharmacien non validé
        if (user.role == Role.PHARMACIEN) {
            when (user.statut) {
                StatutCompte.EN_ATTENTE -> return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(mapOf("message" to "Votre compte pharmacien est en attente de validation par l'administrateur."))
                StatutCompte.REFUSE -> return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(mapOf("message" to "Votre demande a été refusée." + (user.motifRefus?.let { " Motif : $it" } ?: "")))
                StatutCompte.VALIDE -> { /* OK */ }
            }
        }

        val token = jwtService.generateToken(user.email, user.role.name)
        return ResponseEntity.ok(LoginResponse(token, user.email, user.nom, user.role.name))
    }

    @PostMapping("/register")
    fun register(@RequestBody r: RegisterRequest): ResponseEntity<Any> {
        val nom = r.nom.trim()
        val email = r.email.trim().lowercase()

        if (nom.length !in 2..100)
            return error(HttpStatus.BAD_REQUEST, "Le nom doit contenir entre 2 et 100 caractères")
        if (email.length > 254 || !EMAIL_REGEX.matches(email))
            return error(HttpStatus.BAD_REQUEST, "Adresse e-mail invalide")
        if (r.password.length < 8)
            return error(HttpStatus.BAD_REQUEST, "Le mot de passe doit contenir 8 caractères minimum")
        if (r.password.toByteArray().size > 72)
            return error(HttpStatus.BAD_REQUEST, "Le mot de passe est trop long (72 caractères maximum)")

        if (utilisateurRepository.findByEmail(email) != null)
            return error(HttpStatus.CONFLICT, "Cet email est déjà utilisé")

        val user = try {
            utilisateurRepository.save(
                Utilisateur(
                    email = email,
                    passwordHash = passwordEncoder.encode(r.password)!!,
                    nom = nom,
                    role = Role.UTILISATEUR,
                    statut = StatutCompte.VALIDE
                )
            )
        } catch (e: DataIntegrityViolationException) {
            return error(HttpStatus.CONFLICT, "Cet email est déjà utilisé")
        }

        val token = jwtService.generateToken(user.email, user.role.name)
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(LoginResponse(token, user.email, user.nom, user.role.name))
    }

    @PostMapping("/register-pharmacien")
    fun registerPharmacien(@RequestBody r: RegisterPharmacienRequest): ResponseEntity<Any> {
        val nom = r.nom.trim()
        val email = r.email.trim().lowercase()
        val num = r.numeroAutorisation.trim()
        val just = r.justificatif?.trim()?.ifBlank { null }

        if (nom.length !in 2..100)
            return error(HttpStatus.BAD_REQUEST, "Le nom doit contenir entre 2 et 100 caractères")
        if (email.length > 254 || !EMAIL_REGEX.matches(email))
            return error(HttpStatus.BAD_REQUEST, "Adresse e-mail invalide")
        if (r.password.length < 8)
            return error(HttpStatus.BAD_REQUEST, "Le mot de passe doit contenir 8 caractères minimum")
        if (r.password.toByteArray().size > 72)
            return error(HttpStatus.BAD_REQUEST, "Le mot de passe est trop long (72 caractères maximum)")
        if (num.isBlank())
            return error(HttpStatus.BAD_REQUEST, "Le numéro d'autorisation est obligatoire")

        if (utilisateurRepository.findByEmail(email) != null)
            return error(HttpStatus.CONFLICT, "Cet email est déjà utilisé")

        val user = try {
            utilisateurRepository.save(
                Utilisateur(
                    email = email,
                    passwordHash = passwordEncoder.encode(r.password)!!,
                    nom = nom,
                    role = Role.PHARMACIEN,
                    statut = StatutCompte.EN_ATTENTE,
                    numeroAutorisation = num,
                    justificatif = just
                )
            )
        } catch (e: DataIntegrityViolationException) {
            return error(HttpStatus.CONFLICT, "Cet email est déjà utilisé")
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(
            mapOf(
                "message" to "Votre demande a été envoyée. Un administrateur doit la valider avant que vous puissiez vous connecter.",
                "email" to user.email
            )
        )
    }

    @PutMapping("/me")
    fun updateMe(@RequestBody r: UpdateProfileRequest, principal: Principal?): ResponseEntity<Any> {
        val email = principal?.name
            ?: return error(HttpStatus.UNAUTHORIZED, "Non authentifié")
        val user = utilisateurRepository.findByEmail(email)
            ?: return error(HttpStatus.NOT_FOUND, "Utilisateur introuvable")

        val newNom = r.nom?.trim()
        if (newNom != null) {
            if (newNom.length !in 2..100)
                return error(HttpStatus.BAD_REQUEST, "Le nom doit contenir entre 2 et 100 caractères")
            user.nom = newNom
        }

        val newPwd = r.nouveauMotDePasse
        if (!newPwd.isNullOrEmpty()) {
            val oldPwd = r.ancienMotDePasse ?: ""
            if (!passwordEncoder.matches(oldPwd, user.passwordHash))
                return error(HttpStatus.BAD_REQUEST, "Ancien mot de passe incorrect")
            if (newPwd.length < 8)
                return error(HttpStatus.BAD_REQUEST, "Le nouveau mot de passe doit contenir 8 caractères minimum")
            if (newPwd.toByteArray().size > 72)
                return error(HttpStatus.BAD_REQUEST, "Le mot de passe est trop long (72 caractères maximum)")
            user.passwordHash = passwordEncoder.encode(newPwd)!!
        }

        val saved = utilisateurRepository.save(user)
        return ResponseEntity.ok(UserProfileResponse(saved.email, saved.nom, saved.role.name))
    }

    private fun error(status: HttpStatus, message: String): ResponseEntity<Any> =
        ResponseEntity.status(status).body(mapOf("message" to message))
}