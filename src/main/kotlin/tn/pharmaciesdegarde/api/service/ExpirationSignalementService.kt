package tn.pharmaciesdegarde.api.service

import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tn.pharmaciesdegarde.api.repository.SignalementPharmacieRepository
import java.time.LocalDateTime

@Service
class ExpirationSignalementService(
    private val signalementRepository: SignalementPharmacieRepository
) {
    @Scheduled(fixedRate = 60_000)   // toutes les minutes
    @Transactional
    fun verifier() {
        val now = LocalDateTime.now()
        val nombre = signalementRepository.marquerExpires(
            now.minusHours(Validite.HEURES),
            now.minusHours(Validite.HEURES_CONFIRMATION),
            now
        )
        if (nombre > 0) println("$nombre signalement(s) expiré(s)")
    }
}