package tn.pharmaciesdegarde.api.config

import org.hibernate.internal.util.collections.CollectionHelper.listOf
import org.springframework.boot.CommandLineRunner
import org.springframework.stereotype.Component
import tn.pharmaciesdegarde.api.entity.Medicament
import tn.pharmaciesdegarde.api.repository.MedicamentRepository
import java.sql.DriverManager.println

@Component
class MedicamentSeeder(private val repo: MedicamentRepository) : CommandLineRunner {
    override fun run(vararg args: String) {
        if (repo.count() > 0L) return
        repo.saveAll(listOf(
            Medicament(nomCommercial = "Doliprane", nomGenerique = "Paracétamol", forme = "Comprimé", dosage = "500mg"),
            Medicament(nomCommercial = "Doliprane", nomGenerique = "Paracétamol", forme = "Comprimé", dosage = "1g"),
            Medicament(nomCommercial = "Efferalgan", nomGenerique = "Paracétamol", forme = "Comprimé", dosage = "500mg"),
            Medicament(nomCommercial = "Nurofen", nomGenerique = "Ibuprofène", forme = "Comprimé", dosage = "200mg"),
            Medicament(nomCommercial = "Advil", nomGenerique = "Ibuprofène", forme = "Comprimé", dosage = "400mg"),
            Medicament(nomCommercial = "Amoxil", nomGenerique = "Amoxicilline", forme = "Gélule", dosage = "500mg"),
            Medicament(nomCommercial = "Clamoxyl", nomGenerique = "Amoxicilline", forme = "Sirop", dosage = "250mg/5ml"),
            Medicament(nomCommercial = "Ventoline", nomGenerique = "Salbutamol", forme = "Inhalateur", dosage = "100µg"),
            Medicament(nomCommercial = "Augmentin", nomGenerique = "Amoxicilline/Acide clavulanique", forme = "Comprimé", dosage = "1g"),
            Medicament(nomCommercial = "Spasfon", nomGenerique = "Phloroglucinol", forme = "Comprimé", dosage = "80mg"),
            Medicament(nomCommercial = "Imodium", nomGenerique = "Lopéramide", forme = "Gélule", dosage = "2mg"),
            Medicament(nomCommercial = "Smecta", nomGenerique = "Diosmectite", forme = "Sachet", dosage = "3g"),
            Medicament(nomCommercial = "Toplexil", nomGenerique = "Oxomémazine", forme = "Sirop", dosage = "0.33mg/ml"),
            Medicament(nomCommercial = "Fervex", nomGenerique = "Paracétamol/Vitamine C", forme = "Sachet", dosage = "500mg"),
            Medicament(nomCommercial = "Maalox", nomGenerique = "Hydroxyde d'aluminium", forme = "Comprimé", dosage = "400mg")
        ))
        println("Seed : 15 médicaments insérés")
    }
}