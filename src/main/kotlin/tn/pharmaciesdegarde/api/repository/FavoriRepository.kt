package tn.pharmaciesdegarde.api.repository

import org.springframework.data.jpa.repository.JpaRepository
import tn.pharmaciesdegarde.api.entity.Favori

interface FavoriRepository : JpaRepository<Favori, Long> {
    fun findByEmailUtilisateur(emailUtilisateur: String): List<Favori>
    fun findByEmailUtilisateurAndPharmacieId(emailUtilisateur: String, pharmacieId: Long): Favori?
}