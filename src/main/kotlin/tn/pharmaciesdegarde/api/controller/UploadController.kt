package tn.pharmaciesdegarde.api.controller

import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import java.io.File
import java.util.UUID

@RestController
@RequestMapping("/api/auth")
class UploadController(
    @Value("\${uploads.dir:uploads}") private val uploadsDir: String
) {
    private val allowedExtensions = setOf("pdf", "png", "jpg", "jpeg", "webp")
    private val allowedMimeTypes = setOf(
        "application/pdf",
        "image/png",
        "image/jpeg",
        "image/webp"
    )

    @PostMapping("/upload-justificatif")
    fun upload(@RequestParam("file") file: MultipartFile): ResponseEntity<Any> {
        println("Upload reçu : name=${file.originalFilename}, size=${file.size}, type=${file.contentType}")

        if (file.isEmpty) return ResponseEntity.badRequest()
            .body(mapOf("message" to "Fichier vide"))

        if (file.size > 5 * 1024 * 1024) return ResponseEntity.badRequest()
            .body(mapOf("message" to "Fichier trop volumineux (5 MB max)"))

        val ext = file.originalFilename?.substringAfterLast('.', "")?.lowercase() ?: ""
        val mime = file.contentType ?: ""

        if (ext !in allowedExtensions || mime !in allowedMimeTypes)
            return ResponseEntity.badRequest()
                .body(mapOf("message" to "Format non accepté (PDF, PNG, JPG, WEBP uniquement)"))

        val dir = File(uploadsDir).apply { mkdirs() }.absoluteFile
        val filename = "${UUID.randomUUID()}.$ext"
        val target = File(dir, filename)
        file.transferTo(target)

        return ResponseEntity.ok(
            mapOf(
                "filename" to filename,
                "url" to "/api/auth/uploads/$filename"   // ← correspond au @GetMapping ci-dessous
            )
        )
    }

    @GetMapping("/uploads/{filename}")
    fun download(@PathVariable filename: String): ResponseEntity<Any> {
        if (filename.contains("..") || filename.contains("/") || filename.contains("\\"))
            return ResponseEntity.badRequest().body(mapOf("message" to "Nom de fichier invalide"))

        val f = File(uploadsDir, filename)
        if (!f.exists()) return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(mapOf("message" to "Fichier introuvable"))

        return ResponseEntity.ok()
            .header("Content-Disposition", "inline; filename=\"$filename\"")
            .body(f.readBytes())
    }
}