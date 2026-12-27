package tn.pharmaciesdegarde.api.service

import org.springframework.stereotype.Service
import tn.pharmaciesdegarde.api.entity.*
import tn.pharmaciesdegarde.api.repository.GardeRepository
import tn.pharmaciesdegarde.api.repository.SignalementPharmacieRepository
import java.time.LocalDateTime

@Service
class FiabiliteService(
    private val gardeRepository: GardeRepository,
    private val signalementRepository: SignalementPharmacieRepository
) {
    fun appliquer(pharmacies: List<Pharmacie>) {
        val now = LocalDateTime.now()
        val deGarde = gardeRepository
            .findByDateDebutLessThanEqualAndDateFinGreaterThanEqual(now, now)
            .map { it.pharmacie.id }.toSet()
        val recents = signalementRepository.findByDateAfter(now.minusHours(3))
            .groupBy { it.pharmacieId }

        pharmacies.forEach { p ->
            p.statut = calculer(p.id in deGarde, recents[p.id].orEmpty())
        }
    }

    private fun calculer(deGarde: Boolean, liste: List<SignalementPharmacie>): StatutFiabilite {
        val avis = liste.sortedByDescending { it.date }.distinctBy { it.emailUtilisateur }

        val officiel = avis.firstOrNull { it.roleAuteur == Role.ADMIN }
            ?: avis.firstOrNull { it.roleAuteur == Role.PHARMACIEN }
        officiel?.let {
            return if (it.type == TypeSignalementPharmacie.OUVERTE) StatutFiabilite.CONFIRMEE_OUVERTE
            else StatutFiabilite.SIGNALEE_FERMEE
        }

        val fermee = avis.count { it.type == TypeSignalementPharmacie.FERMEE }
        val ouverte = avis.size - fermee
        return when {
            fermee >= 2 && fermee > ouverte -> StatutFiabilite.SIGNALEE_FERMEE
            deGarde -> StatutFiabilite.DE_GARDE
            else -> StatutFiabilite.NON_CONFIRMEE
        }
    }
}