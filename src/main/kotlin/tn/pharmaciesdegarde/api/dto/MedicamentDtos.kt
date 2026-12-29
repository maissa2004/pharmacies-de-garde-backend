package tn.pharmaciesdegarde.api.dto

data class MedicamentDto(
    val id: Long,
    val nomCommercial: String,
    val nomGenerique: String,
    val forme: String? = null,
    val dosage: String? = null
)

data class PharmacieStockDto(
    val pharmacieId: Long,
    val pharmacieNom: String,
    val ville: String,
    val gouvernorat: String,
    val quantite: Int
)

data class StockItemDto(
    val stockId: Long,
    val medicamentId: Long,
    val nomCommercial: String,
    val nomGenerique: String,
    val forme: String? = null,
    val dosage: String? = null,
    val quantite: Int
)

data class MouvementRequest(val medicamentId: Long, val quantite: Int)