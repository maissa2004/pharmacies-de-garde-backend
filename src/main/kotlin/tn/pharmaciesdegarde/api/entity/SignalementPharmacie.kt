package tn.pharmaciesdegarde.api.entity

import jakarta.persistence.*
import java.time.LocalDateTime

enum class StatutFiabilite { DE_GARDE, CONFIRMEE_OUVERTE, SIGNALEE_FERMEE, NON_CONFIRMEE }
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
    @Column(nullable = false) var date: LocalDateTime = LocalDateTime.now()
)