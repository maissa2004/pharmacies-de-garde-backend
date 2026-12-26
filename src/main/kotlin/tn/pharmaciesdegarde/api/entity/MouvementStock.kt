package tn.pharmaciesdegarde.api.entity

import jakarta.persistence.*
import java.time.LocalDateTime

enum class TypeMouvement { ENTREE, SORTIE }

@Entity
@Table(name = "mouvement_stock")
class MouvementStock(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(nullable = false) var pharmacieId: Long,
    @Column(nullable = false) var medicamentId: Long,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false) var type: TypeMouvement,
    @Column(nullable = false) var quantite: Int,
    @Column(nullable = false) var date: LocalDateTime = LocalDateTime.now()
)