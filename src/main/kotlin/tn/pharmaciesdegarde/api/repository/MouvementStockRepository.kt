package tn.pharmaciesdegarde.api.repository

import org.springframework.data.jpa.repository.JpaRepository
import tn.pharmaciesdegarde.api.entity.MouvementStock

interface MouvementStockRepository : JpaRepository<MouvementStock, Long> {
    fun findByPharmacieIdOrderByDateDesc(pharmacieId: Long): List<MouvementStock>
}