package tn.pharmaciesdegarde.api.entity

import jakarta.persistence.*
import java.time.LocalDateTime

enum class TypeSignalementMedicament { DISPONIBLE, RUPTURE }

@Entity
@Table(name = "signalement_medicament")
class SignalementMedicament(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "medicament_id", nullable = false)
    var medicament: Medicament,
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "pharmacie_id", nullable = false)
    var pharmacie: Pharmacie,
    @Column(nullable = false) var emailUtilisateur: String,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false) var type: TypeSignalementMedicament,
    @Column(nullable = false) var date: LocalDateTime = LocalDateTime.now()
)