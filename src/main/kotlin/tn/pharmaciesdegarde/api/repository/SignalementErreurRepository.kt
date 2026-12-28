package tn.pharmaciesdegarde.api.repository

import org.springframework.data.jpa.repository.JpaRepository
import tn.pharmaciesdegarde.api.entity.*

interface SignalementErreurRepository : JpaRepository<SignalementErreur, Long> {
    fun findByStatutOrderByDateDesc(statut: StatutErreur): List<SignalementErreur>
    fun existsByPharmacieIdAndEmailUtilisateurAndTypeAndStatut(
        pharmacieId: Long, emailUtilisateur: String, type: TypeErreur, statut: StatutErreur
    ): Boolean
}