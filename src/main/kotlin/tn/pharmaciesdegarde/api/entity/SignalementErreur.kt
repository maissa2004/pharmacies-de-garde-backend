package tn.pharmaciesdegarde.api.entity

import jakarta.persistence.*
import java.time.LocalDateTime

enum class TypeErreur { NOM, ADRESSE, TELEPHONE, HORAIRES, POSITION, N_EXISTE_PLUS, AUTRE }
enum class StatutErreur { EN_ATTENTE, TRAITE, REJETE }

@Entity
@Table(name = "signalement_erreur")
class SignalementErreur(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(nullable = false) var pharmacieId: Long,
    @Column(nullable = false) var emailUtilisateur: String,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false) var type: TypeErreur,
    @Column(length = 300) var detail: String? = null,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false) var statut: StatutErreur = StatutErreur.EN_ATTENTE,
    @Column(nullable = false) var date: LocalDateTime = LocalDateTime.now()
)