package tn.pharmaciesdegarde.api.entity

import jakarta.persistence.*

@Entity
@Table(name = "medicament")
class Medicament(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(nullable = false) var nomCommercial: String,
    @Column(nullable = false) var nomGenerique: String,
    var forme: String? = null,       // comprimé, sirop, injectable…
    var dosage: String? = null       // 500mg, 1g…
)