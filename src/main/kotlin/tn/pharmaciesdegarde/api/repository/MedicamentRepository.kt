package tn.pharmaciesdegarde.api.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import tn.pharmaciesdegarde.api.entity.Medicament

interface MedicamentRepository : JpaRepository<Medicament, Long> {
    @Query("""
        SELECT m FROM Medicament m
        WHERE LOWER(m.nomCommercial) LIKE LOWER(CONCAT('%', :q, '%'))
           OR LOWER(m.nomGenerique) LIKE LOWER(CONCAT('%', :q, '%'))
    """)
    fun search(@Param("q") q: String): List<Medicament>

    fun findByNomCommercialIgnoreCase(nom: String): Medicament?
}