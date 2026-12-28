package tn.pharmaciesdegarde.api.service

import org.springframework.stereotype.Service
import tn.pharmaciesdegarde.api.entity.*
import tn.pharmaciesdegarde.api.repository.GardeRepository
import tn.pharmaciesdegarde.api.repository.SignalementPharmacieRepository
import java.time.LocalDateTime

// durées de validité, partagées avec la tâche d'expiration
object Validite {
    const val HEURES = 2L
    const val HEURES_CONFIRMATION = 24L
}

@Service
class FiabiliteService(
    private val gardeRepository: GardeRepository,
    private val signalementRepository: SignalementPharmacieRepository
) {
    // Priorité : admin, puis pharmacien, puis utilisateurs, puis garde
    fun appliquer(pharmacies: List<Pharmacie>) {
        val now = LocalDateTime.now()
        val deGarde = gardeRepository
            .findByDateDebutLessThanEqualAndDateFinGreaterThanEqual(now, now)
            .map { it.pharmacie.id }.toSet()
        val recents = signalementRepository.findByExpireFalseAndDateAfter(now.minusHours(Validite.HEURES))
            .groupBy { it.pharmacieId }
        val declarations = signalementRepository.findByFinAfter(now)
            .filter { !it.invalide && it.debut?.isAfter(now) != true }
            .groupBy { it.pharmacieId }
        val confirmes = signalementRepository
            .findByExpireFalseAndConfirmeLeAfter(now.minusHours(Validite.HEURES_CONFIRMATION))
            .filter { !it.invalide }
            .groupBy { it.pharmacieId }

        pharmacies.forEach { p ->
            // les anciennes confirmations pharmacien de 3 h sont ignorées
            val avis = recents[p.id].orEmpty()
                .filter { it.roleAuteur != Role.PHARMACIEN }
                .sortedByDescending { it.date }
                .distinctBy { it.emailUtilisateur }
                .filter { !it.invalide }   // après distinctBy : un vieil avis ne revient pas
            val admin = avis.firstOrNull { it.roleAuteur == Role.ADMIN }
            val declaration = declarations[p.id]?.maxByOrNull { it.debut ?: it.date }
            val utilisateurs = avis.filter { it.roleAuteur == Role.UTILISATEUR }
            val fermee = utilisateurs.count { it.type == TypeSignalementPharmacie.FERMEE }
            // des utilisateurs disent « Ouverte » et d'autres « Fermée »
            val contradiction = fermee > 0 && fermee < utilisateurs.size

            // décision de l'admin : un signalement confirmé ou son propre avis, le plus récent gagne
            val confirme = confirmes[p.id]?.maxByOrNull { it.confirmeLe!! }
            val decision = listOfNotNull(
                confirme?.let { it.type to it.confirmeLe!! },
                admin?.let { it.type to it.date }
            ).maxByOrNull { it.second }?.first

            p.statutJusqua = null
            p.statut = when {
                decision != null ->
                    if (decision == TypeSignalementPharmacie.OUVERTE) StatutFiabilite.CONFIRMEE_OUVERTE
                    else StatutFiabilite.CONFIRMEE_FERMEE
                declaration != null -> {
                    p.statutJusqua = declaration.fin
                    if (declaration.type == TypeSignalementPharmacie.OUVERTE) StatutFiabilite.CONFIRMEE_PHARMACIE
                    else StatutFiabilite.FERMEE_PHARMACIE
                }
                contradiction -> StatutFiabilite.A_VERIFIER
                fermee >= 2 -> StatutFiabilite.SIGNALEE_FERMEE
                p.id in deGarde -> StatutFiabilite.DE_GARDE
                else -> StatutFiabilite.NON_CONFIRMEE
            }

            p.verificationRequise = p.statut == StatutFiabilite.A_VERIFIER
            p.confiance = when {
                p.verificationRequise -> "FAIBLE"
                decision != null || declaration != null -> "ELEVE"
                p.statut == StatutFiabilite.SIGNALEE_FERMEE || p.statut == StatutFiabilite.DE_GARDE -> "MOYEN"
                else -> "FAIBLE"
            }
        }
    }
}