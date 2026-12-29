package tn.pharmaciesdegarde.api.controller

import jakarta.transaction.Transactional
import org.springframework.context.ApplicationEventPublisher
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.*
import tn.pharmaciesdegarde.api.dto.MouvementRequest
import tn.pharmaciesdegarde.api.dto.StockItemDto
import tn.pharmaciesdegarde.api.entity.MouvementStock
import tn.pharmaciesdegarde.api.entity.Stock
import tn.pharmaciesdegarde.api.entity.TypeMouvement
import tn.pharmaciesdegarde.api.repository.MedicamentRepository
import tn.pharmaciesdegarde.api.repository.MouvementStockRepository
import tn.pharmaciesdegarde.api.repository.StockRepository
import tn.pharmaciesdegarde.api.repository.UtilisateurRepository
import tn.pharmaciesdegarde.api.service.StockReapprovisionne

@RestController
@RequestMapping("/api/pharmacien/stock")
class PharmacienStockController(
    private val utilisateurRepository: UtilisateurRepository,
    private val medicamentRepository: MedicamentRepository,
    private val stockRepository: StockRepository,
    private val mouvementRepository: MouvementStockRepository,
    private val events: ApplicationEventPublisher
) {

    private fun currentPharmacieId(): Long? {
        val email = SecurityContextHolder.getContext().authentication?.name ?: return null
        return utilisateurRepository.findByEmail(email)?.pharmacieId
    }

    // US16 — Liste de mon stock
    @GetMapping
    fun monStock(): ResponseEntity<Any> {
        val pid = currentPharmacieId()
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("message" to "Aucune pharmacie associée"))
        val stocks = stockRepository.findByPharmacieId(pid)
        return ResponseEntity.ok(stocks.map { toItem(it) })
    }

    // US14 — Entrée de stock
    @Transactional
    @PostMapping("/entree")
    fun entree(@RequestBody r: MouvementRequest): ResponseEntity<Any> {
        val pid = currentPharmacieId()
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("message" to "Aucune pharmacie associée"))
        if (r.quantite <= 0)
            return ResponseEntity.badRequest().body(mapOf("message" to "La quantité doit être positive"))
        if (!medicamentRepository.existsById(r.medicamentId))
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("message" to "Médicament introuvable"))

        val stock = stockRepository.findByPharmacieIdAndMedicamentId(pid, r.medicamentId)
            ?: Stock(pharmacieId = pid, medicamentId = r.medicamentId, quantite = 0)

        val avant = stock.quantite          // lu AVANT l'ajout
        stock.quantite += r.quantite        // une seule fois
        val saved = stockRepository.save(stock)

        mouvementRepository.save(
            MouvementStock(pharmacieId = pid, medicamentId = r.medicamentId,
                type = TypeMouvement.ENTREE, quantite = r.quantite)
        )

        if (avant == 0) events.publishEvent(StockReapprovisionne(r.medicamentId, pid))
        return ResponseEntity.ok(toItem(saved))
    }
    // US15 — Sortie de stock
    @PostMapping("/sortie")
    fun sortie(@RequestBody r: MouvementRequest): ResponseEntity<Any> {
        val pid = currentPharmacieId()
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("message" to "Aucune pharmacie associée"))
        if (r.quantite <= 0)
            return ResponseEntity.badRequest().body(mapOf("message" to "La quantité doit être positive"))
        val stock = stockRepository.findByPharmacieIdAndMedicamentId(pid, r.medicamentId)
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("message" to "Ce médicament n'est pas dans votre stock"))
        if (stock.quantite < r.quantite)
            return ResponseEntity.badRequest().body(mapOf("message" to "Quantité insuffisante (stock actuel : ${stock.quantite})"))

        stock.quantite -= r.quantite
        stockRepository.save(stock)

        mouvementRepository.save(
            MouvementStock(pharmacieId = pid, medicamentId = r.medicamentId,
                type = TypeMouvement.SORTIE, quantite = r.quantite)
        )
        return ResponseEntity.ok(toItem(stock))
    }

    private fun toItem(s: Stock): StockItemDto {
        val m = medicamentRepository.findById(s.medicamentId).orElseThrow()
        return StockItemDto(s.id!!, m.id!!, m.nomCommercial, m.nomGenerique, m.forme, m.dosage, s.quantite)
    }
}