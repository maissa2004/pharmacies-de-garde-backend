package tn.pharmaciesdegarde.api.controller

import jakarta.transaction.Transactional
import org.springframework.context.ApplicationEventPublisher
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import tn.pharmaciesdegarde.api.dto.MouvementRequest
import tn.pharmaciesdegarde.api.dto.MouvementStockDto
import tn.pharmaciesdegarde.api.dto.StockImportResultDto
import tn.pharmaciesdegarde.api.dto.StockItemDto
import tn.pharmaciesdegarde.api.entity.MouvementStock
import tn.pharmaciesdegarde.api.entity.Notification
import tn.pharmaciesdegarde.api.entity.Stock
import tn.pharmaciesdegarde.api.entity.TypeMouvement
import tn.pharmaciesdegarde.api.repository.MedicamentRepository
import tn.pharmaciesdegarde.api.repository.MouvementStockRepository
import tn.pharmaciesdegarde.api.repository.NotificationRepository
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
    private val notificationRepository: NotificationRepository,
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
        notifierStockFaible(pid, r.medicamentId, stock.quantite)
        return ResponseEntity.ok(toItem(stock))
    }

    private fun notifierStockFaible(pid: Long, medicamentId: Long, quantite: Int) {
        if (quantite > 5) return
        val pharmacien = utilisateurRepository.findByPharmacieId(pid) ?: return
        val med = medicamentRepository.findById(medicamentId).orElse(null) ?: return
        val msg = if (quantite == 0) {
            "Rupture de stock : ${med.nomCommercial} (0 restant)"
        } else {
            "Stock faible : ${med.nomCommercial} ($quantite restant(s))"
        }
        notificationRepository.save(
            Notification(
                emailUtilisateur = pharmacien.email,
                message = msg,
                medicamentId = medicamentId,
                pharmacieId = pid
            )
        )
    }

    // Historique des mouvements de stock
    @GetMapping("/mouvements")
    fun mouvements(): ResponseEntity<Any> {
        val pid = currentPharmacieId()
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("message" to "Aucune pharmacie associée"))
        val list = mouvementRepository.findByPharmacieIdOrderByDateDesc(pid).take(50).map { mv ->
            val medName = medicamentRepository.findById(mv.medicamentId).orElse(null)?.nomCommercial ?: "#${mv.medicamentId}"
            MouvementStockDto(
                id = mv.id!!,
                medicamentId = mv.medicamentId,
                nomCommercial = medName,
                type = mv.type.name,
                quantite = mv.quantite,
                date = mv.date.toString()
            )
        }
        return ResponseEntity.ok(list)
    }

    // Import CSV de stock : colonnes "nom,quantite" (séparateur , ou ;)
    @Transactional
    @PostMapping("/import")
    fun importCsv(@RequestParam("file") file: MultipartFile): ResponseEntity<Any> {
        val pid = currentPharmacieId()
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("message" to "Aucune pharmacie associée"))
        if (file.isEmpty) {
            return ResponseEntity.badRequest().body(mapOf("message" to "Fichier CSV vide"))
        }
        val lines = file.inputStream.bufferedReader(Charsets.UTF_8).readLines()
        val allMeds = medicamentRepository.findAll()
        var imported = 0
        val errors = mutableListOf<String>()

        lines.forEachIndexed { idx, rawLine ->
            val line = rawLine.trim()
            if (line.isBlank()) return@forEachIndexed
            if (idx == 0 && (line.lowercase().startsWith("nom") || line.lowercase().startsWith("medicament"))) return@forEachIndexed

            val sep = if (line.contains(';')) ';' else ','
            val parts = line.split(sep).map { it.trim() }
            if (parts.size < 2) {
                errors.add("Ligne ${idx + 1} : format invalide")
                return@forEachIndexed
            }
            val nom = parts[0]
            val qte = parts[1].toIntOrNull()
            if (qte == null || qte <= 0) {
                errors.add("Ligne ${idx + 1} : quantité invalide (${parts[1]})")
                return@forEachIndexed
            }
            val med = allMeds.firstOrNull {
                it.nomCommercial.equals(nom, ignoreCase = true) ||
                    it.nomGenerique.equals(nom, ignoreCase = true)
            }
            if (med == null) {
                errors.add("Ligne ${idx + 1} : médicament introuvable ($nom)")
                return@forEachIndexed
            }
            val stock = stockRepository.findByPharmacieIdAndMedicamentId(pid, med.id!!)
                ?: Stock(pharmacieId = pid, medicamentId = med.id!!, quantite = 0)
            val avant = stock.quantite
            stock.quantite = qte
            stockRepository.save(stock)
            mouvementRepository.save(
                MouvementStock(
                    pharmacieId = pid,
                    medicamentId = med.id!!,
                    type = if (qte >= avant) TypeMouvement.ENTREE else TypeMouvement.SORTIE,
                    quantite = kotlin.math.abs(qte - avant).coerceAtLeast(1)
                )
            )
            if (avant == 0 && qte > 0) events.publishEvent(StockReapprovisionne(med.id!!, pid))
            if (qte <= 5) notifierStockFaible(pid, med.id!!, qte)
            imported++
        }
        return ResponseEntity.ok(StockImportResultDto(importes = imported, erreurs = errors))
    }

    private fun toItem(s: Stock): StockItemDto {
        val m = medicamentRepository.findById(s.medicamentId).orElseThrow()
        return StockItemDto(s.id!!, m.id!!, m.nomCommercial, m.nomGenerique, m.forme, m.dosage, s.quantite)
    }
}