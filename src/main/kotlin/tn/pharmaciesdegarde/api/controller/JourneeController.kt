package tn.pharmaciesdegarde.api.controller

import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.*
import tn.pharmaciesdegarde.api.entity.TypeSignalementPharmacie
import tn.pharmaciesdegarde.api.repository.*
import java.time.LocalDate
import java.time.LocalDateTime

data class PeriodeDto(val type: String, val debut: LocalDateTime, val fin: LocalDateTime)
data class JourneeDto(val pharmacieId: Long, val periodes: List<PeriodeDto>)

// Protégé par la règle existante /api/favoris/**
@RestController
@RequestMapping("/api/favoris/journee")
class JourneeController(
    private val favoriRepository: FavoriRepository,
    private val gardeRepository: GardeRepository,
    private val signalementRepository: SignalementPharmacieRepository
) {
    @GetMapping
    fun journee(): List<JourneeDto> {
        val email = SecurityContextHolder.getContext().authentication!!.name
        val minuit = LocalDate.now().atStartOfDay()
        val demain = minuit.plusDays(1)

        return favoriRepository.findByEmailUtilisateur(email).map { f ->
            val gardes = gardeRepository.findByPharmacieIdOrderByDateDebut(f.pharmacieId)
                .filter { it.dateDebut < demain && it.dateFin > minuit }
                .map { PeriodeDto("GARDE", maxOf(it.dateDebut, minuit), minOf(it.dateFin, demain)) }

            // déclarations du pharmacien : les seules qui ont une fin
            val declarations = signalementRepository
                .findByPharmacieIdAndFinAfterOrderByDebut(f.pharmacieId, minuit)
                .filter { !it.invalide }
                .mapNotNull { s ->
                    val debut = maxOf(s.debut ?: s.date, minuit)
                    val fin = minOf(s.fin!!, demain)
                    if (debut >= fin) return@mapNotNull null
                    val type = if (s.type == TypeSignalementPharmacie.OUVERTE) "OUVERTE" else "FERMEE"
                    PeriodeDto(type, debut, fin)
                }

            // l'ordre compte : une déclaration passe avant la garde
            JourneeDto(f.pharmacieId, gardes + declarations)
        }
    }
}