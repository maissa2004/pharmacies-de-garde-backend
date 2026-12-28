package tn.pharmaciesdegarde.api.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import tn.pharmaciesdegarde.api.entity.SignalementPharmacie
import java.time.LocalDateTime

interface SignalementPharmacieRepository : JpaRepository<SignalementPharmacie, Long> {
    fun findByDateAfter(date: LocalDateTime): List<SignalementPharmacie>
    fun findFirstByPharmacieIdAndEmailUtilisateurOrderByDateDesc(
        pharmacieId: Long, emailUtilisateur: String
    ): SignalementPharmacie?

    // déclarations du pharmacien (les seules lignes qui ont une date de fin)
    fun findByFinAfter(date: LocalDateTime): List<SignalementPharmacie>
    fun findByPharmacieIdAndFinAfterOrderByDebut(pharmacieId: Long, date: LocalDateTime): List<SignalementPharmacie>

    fun findByExpireFalseAndDateAfter(date: LocalDateTime): List<SignalementPharmacie>
    fun findByExpireFalseAndConfirmeLeAfter(date: LocalDateTime): List<SignalementPharmacie>
    fun findByExpireFalseOrderByDateDesc(): List<SignalementPharmacie>

    @Modifying
    @Query("""
        UPDATE SignalementPharmacie s SET s.expire = true
        WHERE s.expire = false AND (
            (s.confirmeLe IS NOT NULL AND s.confirmeLe < :limiteConfirmes)
            OR (s.confirmeLe IS NULL AND s.fin IS NULL AND s.date < :limite)
            OR (s.confirmeLe IS NULL AND s.fin IS NOT NULL AND s.fin <= :maintenant)
        )
    """)
    fun marquerExpires(limite: LocalDateTime, limiteConfirmes: LocalDateTime, maintenant: LocalDateTime): Int
}