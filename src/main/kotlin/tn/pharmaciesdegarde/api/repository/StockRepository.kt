package tn.pharmaciesdegarde.api.repository

import org.springframework.data.jpa.repository.JpaRepository
import tn.pharmaciesdegarde.api.entity.Stock

interface StockRepository : JpaRepository<Stock, Long> {
    fun findByPharmacieId(pharmacieId: Long): List<Stock>
    fun findByPharmacieIdAndMedicamentId(pharmacieId: Long, medicamentId: Long): Stock?
    fun findByMedicamentIdAndQuantiteGreaterThan(medicamentId: Long, quantite: Int): List<Stock>
}