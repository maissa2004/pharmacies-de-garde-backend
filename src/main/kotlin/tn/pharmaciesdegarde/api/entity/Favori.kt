package tn.pharmaciesdegarde.api.entity

import jakarta.persistence.*

@Entity
@Table(name = "favori", uniqueConstraints = [UniqueConstraint(columnNames = ["email_utilisateur", "pharmacie_id"])])
class Favori(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "email_utilisateur", nullable = false) var emailUtilisateur: String,
    @Column(name = "pharmacie_id", nullable = false) var pharmacieId: Long
)