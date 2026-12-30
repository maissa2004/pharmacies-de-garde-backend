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
    val quantite: Int,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val statut: String = "NON_CONFIRMEE"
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

data class MouvementStockDto(
    val id: Long,
    val medicamentId: Long,
    val nomCommercial: String,
    val type: String,
    val quantite: Int,
    val date: String
)

data class StockImportResultDto(
    val importes: Int,
    val erreurs: List<String>
)

data class MouvementRequest(val medicamentId: Long, val quantite: Int)