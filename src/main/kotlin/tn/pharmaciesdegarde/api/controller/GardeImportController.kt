package tn.pharmaciesdegarde.api.controller

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import tn.pharmaciesdegarde.api.entity.Garde
import tn.pharmaciesdegarde.api.entity.TypeGarde
import tn.pharmaciesdegarde.api.repository.GardeRepository
import tn.pharmaciesdegarde.api.repository.PharmacieRepository
import tn.pharmaciesdegarde.api.service.GardeRules
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.text.Normalizer
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

data class RejetDto(val ligne: Int, val categorie: String, val motif: String)
data class ImportResultDto(val importees: Int, val rejets: List<RejetDto>)

// /api/admin/** est déjà réservé à l'ADMIN dans SpringConfig
@RestController
@RequestMapping("/api/admin/gardes")
class GardeImportController(
    private val gardeRepository: GardeRepository,
    private val pharmacieRepository: PharmacieRepository
) {
    private val formats = listOf("uuuu-MM-dd HH:mm", "dd/MM/uuuu HH:mm")
        .map { DateTimeFormatter.ofPattern(it).withResolverStyle(ResolverStyle.STRICT) }

    @PostMapping("/import")
    fun importer(@RequestParam("file") file: MultipartFile): ResponseEntity<Any> {
        val lignes = decoder(file.bytes).removePrefix("\uFEFF").lines()
        val entete = lignes.firstOrNull().orEmpty()
        val sep = if (';' in entete) ';' else ','
        val attendu = listOf("pharmacie", "gouvernorat", "debut", "fin", "type")
        if (entete.split(sep).map { normaliser(it) } != attendu)
            return ResponseEntity.badRequest().body(
                mapOf("message" to "En-tête attendu : pharmacie;gouvernorat;debut;fin;type")
            )

        val pharmacies = pharmacieRepository.findAll()
            .groupBy { normaliser(it.nom) to normaliser(it.gouvernorat) }
        val rejets = mutableListOf<RejetDto>()
        var importees = 0

        lignes.forEachIndexed { i, brute ->
            // on ignore l'en-tête et les lignes vides (Excel produit parfois ";;;;")
            if (i == 0 || brute.all { it == sep || it.isWhitespace() }) return@forEachIndexed
            val numero = i + 1
            fun rejeter(motif: String, categorie: String = "ERREUR") {
                rejets += RejetDto(numero, categorie, motif)
            }

            val c = brute.split(sep).map { it.trim().removeSurrounding("\"").trim() }
            if (c.size != 5) return@forEachIndexed rejeter("5 colonnes attendues, ${c.size} trouvées")

            val trouvees = pharmacies[normaliser(c[0]) to normaliser(c[1])].orEmpty()
            if (trouvees.isEmpty())
                return@forEachIndexed rejeter("Pharmacie « ${c[0]} » introuvable à ${c[1]}")
            if (trouvees.size > 1)
                return@forEachIndexed rejeter("Plusieurs pharmacies « ${c[0]} » à ${c[1]}")
            val pharmacie = trouvees.single()
            val pid = pharmacie.id!!

            val debut = lireDate(c[2]) ?: return@forEachIndexed rejeter("Date de début invalide : ${c[2]}")
            val fin = lireDate(c[3]) ?: return@forEachIndexed rejeter("Date de fin invalide : ${c[3]}")
            val type = TypeGarde.entries.firstOrNull { it.name.equals(c[4], ignoreCase = true) }
                ?: return@forEachIndexed rejeter("Type inconnu : ${c[4]}")

            if (!fin.isAfter(debut))
                return@forEachIndexed rejeter("La fin doit être postérieure au début")
            GardeRules.validate(type, debut, fin)?.let { return@forEachIndexed rejeter(it) }

            // Les lignes déjà importées sont en base : le fichier est donc aussi contrôlé contre lui-même
            val doublon = gardeRepository.findByPharmacieIdOrderByDateDebut(pid)
                .any { it.dateDebut == debut && it.dateFin == fin }
            if (doublon)
                return@forEachIndexed rejeter("${pharmacie.nom} a déjà cette garde", "DOUBLON")
            if (gardeRepository.existsByPharmacieIdAndDateDebutLessThanAndDateFinGreaterThan(pid, fin, debut))
                return@forEachIndexed rejeter(
                    "${pharmacie.nom} a déjà une garde sur cette période", "CHEVAUCHEMENT"
                )

            gardeRepository.save(Garde(pharmacie = pharmacie, dateDebut = debut, dateFin = fin, type = type))
            importees++
        }
        return ResponseEntity.ok(ImportResultDto(importees, rejets))
    }

    private fun lireDate(texte: String): LocalDateTime? =
        formats.firstNotNullOfOrNull { runCatching { LocalDateTime.parse(texte, it) }.getOrNull() }

    // UTF-8, sinon l'encodage d'Excel en français
    private fun decoder(octets: ByteArray): String = try {
        Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(octets)).toString()
    } catch (e: CharacterCodingException) {
        String(octets, Charset.forName("windows-1252"))
    }

    // sans accents ni majuscules
    private fun normaliser(s: String) = Normalizer.normalize(s.trim(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").lowercase()
}