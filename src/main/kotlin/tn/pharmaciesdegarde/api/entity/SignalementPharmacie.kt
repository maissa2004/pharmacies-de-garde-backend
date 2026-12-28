package tn.pharmaciesdegarde.api.entity

import jakarta.persistence.*
import java.time.LocalDateTime

enum class StatutFiabilite { DE_GARDE, CONFIRMEE_PHARMACIE, FERMEE_PHARMACIE, CONFIRMEE_OUVERTE, SIGNALEE_FERMEE, A_VERIFIER, CONFIRMEE_FERMEE, NON_CONFIRMEE }
enum class TypeSignalementPharmacie { OUVERTE, FERMEE }

@Entity
@Table(name = "signalement_pharmacie")
class SignalementPharmacie(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(nullable = false) var pharmacieId: Long,
    @Column(nullable = false) var emailUtilisateur: String,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false) var type: TypeSignalementPharmacie,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false) var roleAuteur: Role = Role.UTILISATEUR,
    @Column(nullable = false) var date: LocalDateTime = LocalDateTime.now(),
    // remplis seulement pour une déclaration « Mon état » du pharmacien
    var debut: LocalDateTime? = null,
    var fin: LocalDateTime? = null,
    var motif: String? = null,
    @org.hibernate.annotations.ColumnDefault("false")
    @Column(nullable = false) var expire: Boolean = false,
    @org.hibernate.annotations.ColumnDefault("false")
    @Column(nullable = false) var invalide: Boolean = false,
    // rempli quand l'admin confirme le signalement
    var confirmeLe: LocalDateTime? = null
)