package tn.esprit.refood.events.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import tn.esprit.refood.events.client.AssociationClient;
import tn.esprit.refood.events.client.AssociationInfo;
import tn.esprit.refood.events.domain.*;
import tn.esprit.refood.events.repository.EvenementRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Données de démonstration, ajoutées une seule fois.
 * Chaque événement est rattaché à une vraie association de MS04 : on attend donc que MS04 réponde,
 * dans un thread à part pour ne pas bloquer le démarrage.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final String PREMIER_EVENEMENT = "Grande collecte de quartier à Tunis";

    private final EvenementRepository evenements;
    private final AssociationClient associationClient;

    public DataInitializer(EvenementRepository evenements, AssociationClient associationClient) {
        this.evenements = evenements;
        this.associationClient = associationClient;
    }

    @Override
    public void run(String... args) {
        if (!evenements.existsByTitre(PREMIER_EVENEMENT)) {
            Thread t = new Thread(this::charger, "donnees-demo");
            t.setDaemon(true);
            t.start();
        }
    }

    private void charger() {
        for (int essai = 1; essai <= 40; essai++) {
            try {
                Thread.sleep(10_000);
                List<AssociationInfo> associations = associationClient.getAnnuaire();
                if (associations.size() >= 4) {
                    ajouter(associations);
                    log.info("Événements de démonstration ajoutés");
                    return;
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                log.info("MS04 n'est pas encore prêt (essai {})", essai);
            }
        }
    }

    private void ajouter(List<AssociationInfo> associations) {
        Long tunis = id(associations, "Tunis Partage");
        Long sfax = id(associations, "Table Ouverte Sfax");
        Long sousse = id(associations, "Sahel Solidaire");
        Long bizerte = id(associations, "Les Jardins de Bizerte");

        evenement(PREMIER_EVENEMENT, TypeEvenement.COLLECTE, tunis, "Place du quartier Bab Souika, Tunis", 6, 9, 4, 40, "collecte",
                "Apportez vos produits secs, conserves et fruits. Les bénévoles trient sur place et préparent les colis de la semaine.",
                "citoyen1", "salma.b", "youssef.k", "ines.m");
        evenement("Atelier cuisine des restes à Sfax", TypeEvenement.ATELIER, sfax, "Maison des jeunes, Sfax", 9, 15, 3, 3, "atelier",
                "Trois recettes avec du pain rassis, des légumes fatigués et des fruits trop mûrs. Petit groupe, tabliers fournis.",
                "karim.z", "nour.h", "mehdi.s", "salma.b", "ines.m");
        evenement("Distribution de paniers à Sousse", TypeEvenement.DISTRIBUTION, sousse, "Local de l'association, Sousse", 4, 17, 2, 60, "distribution",
                "Remise de paniers de légumes et d'épicerie aux familles inscrites. Nous cherchons des bénévoles pour la préparation.",
                "youssef.k", "mehdi.s");
        evenement("Jardin partagé : compost et semis", TypeEvenement.ATELIER, bizerte, "Jardin partagé, Bizerte", 14, 10, 3, 20, "jardin",
                "Apprenez à lancer un compost et préparez les semis de printemps. Ouvert aux familles.",
                "ines.m", "nour.h", "karim.z");
        evenement("Collecte des invendus du marché de Nabeul", TypeEvenement.COLLECTE, tunis, "Marché central, Nabeul", 18, 12, 3, 25, "marche",
                "En fin de marché, nous récupérons les fruits et légumes invendus avec l'accord des marchands.",
                "salma.b");
        evenement("Repas solidaire de Kairouan", TypeEvenement.DISTRIBUTION, sfax, "Salle municipale, Kairouan", 25, 12, 4, 80, "repas",
                "Un repas chaud préparé uniquement avec des produits sauvés dans la semaine, partagé avec les habitants du quartier.",
                "citoyen1", "karim.z");
    }

    private Long id(List<AssociationInfo> associations, String nom) {
        return associations.stream().filter(a -> a.nom().equals(nom)).findFirst().orElse(associations.get(0)).id();
    }

    private void evenement(String titre, TypeEvenement type, Long associationId, String lieu, int dansJours, int heure,
                           int duree, int capacite, String photo, String description, String... participants) {
        Evenement e = new Evenement();
        e.setTitre(titre);
        e.setType(type);
        e.setAssociationId(associationId);
        e.setLieu(lieu);
        e.setDateDebut(LocalDateTime.now().plusDays(dansJours).withHour(heure).withMinute(0).withSecond(0).withNano(0));
        e.setDateFin(e.getDateDebut().plusHours(duree));
        e.setCapacite(capacite);
        e.setDescription(description);
        e.setOrganisateurId("association1");
        e.setUrlImage("/images/" + photo + ".jpg");
        e.setStatut(StatutEvenement.OUVERT);
        LocalDateTime date = LocalDateTime.now().minusDays(3);
        for (String participant : participants) {
            Inscription i = new Inscription();
            i.setParticipantId(participant);
            i.setDateInscription(date = date.plusHours(5));
            i.setStatut(e.placesRestantes() > 0 ? StatutInscription.INSCRIT : StatutInscription.EN_ATTENTE);
            e.addInscription(i);
        }
        e.actualiserStatutCapacite();
        evenements.save(e);
    }
}
