package tn.pharmaciesdegarde.api.repository

import org.springframework.data.jpa.repository.JpaRepository
import tn.pharmaciesdegarde.api.entity.SignalementPharmacie
import java.time.LocalDateTime

interface SignalementPharmacieRepository : JpaRepository<SignalementPharmacie, Long> {
    fun findByDateAfter(date: LocalDateTime): List<SignalementPharmacie>

    fun findFirstByPharmacieIdAndEmailUtilisateurOrderByDateDesc(
        pharmacieId: Long, emailUtilisateur: String
    ): SignalementPharmacie?
}