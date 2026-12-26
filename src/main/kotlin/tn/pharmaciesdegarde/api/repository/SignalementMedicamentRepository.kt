package tn.pharmaciesdegarde.api.repository

import org.springframework.data.jpa.repository.JpaRepository
import tn.pharmaciesdegarde.api.entity.SignalementMedicament

interface SignalementMedicamentRepository : JpaRepository<SignalementMedicament, Long> {
    fun findByMedicamentIdAndPharmacieIdOrderByDateDesc(medicamentId: Long, pharmacieId: Long): List<SignalementMedicament>
}