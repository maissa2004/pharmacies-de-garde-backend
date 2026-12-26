package tn.pharmaciesdegarde.api.controller

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException
import tn.pharmaciesdegarde.api.repository.MedicamentRepository
import tn.pharmaciesdegarde.api.repository.PharmacieRepository
import tn.pharmaciesdegarde.api.repository.StockRepository

data class MedicamentStockDto(
    val medicamentId: Long,
    val nomCommercial: String,
    val nomGenerique: String,
    val forme: String?,
    val dosage: String?,
    val quantite: Int
)

@RestController
@RequestMapping("/api/pharmacies")
class PharmacieMedicamentController(
    private val pharmacieRepository: PharmacieRepository,
    private val stockRepository: StockRepository,
    private val medicamentRepository: MedicamentRepository
) {
    @GetMapping("/{id}/medicaments")
    fun getMedicamentsPourPharmacie(@PathVariable id: Long): List<MedicamentStockDto> {
        val opt = pharmacieRepository.findById(id)
        if (opt.isEmpty) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Pharmacie introuvable")
        }

        val stocks = stockRepository.findByPharmacieId(id).filter { it.quantite > 0 }
        val medicaments = medicamentRepository.findAllById(stocks.map { it.medicamentId })
            .associateBy { it.id }

        return stocks
            .mapNotNull { s ->
                val med = medicaments[s.medicamentId] ?: return@mapNotNull null
                MedicamentStockDto(
                    medicamentId = med.id!!,
                    nomCommercial = med.nomCommercial,
                    nomGenerique = med.nomGenerique,
                    forme = med.forme,
                    dosage = med.dosage,
                    quantite = s.quantite
                )
            }
            .sortedBy { it.nomCommercial }
    }
}