package tn.pharmaciesdegarde.api.entity

import jakarta.persistence.*

@Entity
@Table(
    name = "stock",
    uniqueConstraints = [UniqueConstraint(columnNames = ["pharmacie_id", "medicament_id"])]
)
class Stock(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "pharmacie_id", nullable = false) var pharmacieId: Long,
    @Column(name = "medicament_id", nullable = false) var medicamentId: Long,
    @Column(nullable = false) var quantite: Int = 0
)