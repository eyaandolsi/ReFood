package tn.esprit.refood.donations.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tn.esprit.refood.donations.client.OfferClient;
import tn.esprit.refood.donations.client.OffreInfo;
import tn.esprit.refood.donations.entity.*;
import tn.esprit.refood.donations.repository.*;

import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Données de démonstration, ajoutées une seule fois.
 * Les associations et leurs besoins sont créés tout de suite. Les dons pointent vers de vraies offres de MS01 :
 * on attend donc que MS01 réponde, dans un thread à part pour ne pas bloquer le démarrage.
 */
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final String PREMIERE_ASSOCIATION = "Tunis Partage";

    private final AssociationRepository associations;
    private final BesoinRepository besoins;
    private final DonRepository dons;
    private final OfferClient offerClient;
    private final TransactionTemplate transaction;

    @Override
    public void run(String... args) {
        if (associations.existsByNom(PREMIERE_ASSOCIATION)) {
            return;
        }
        List<Association> creees = transaction.execute(statut -> associationsEtBesoins());
        Thread t = new Thread(() -> attendreOffres(creees), "donnees-demo");
        t.setDaemon(true);
        t.start();
    }

    private List<Association> associationsEtBesoins() {
        Association tunis = association(PREMIERE_ASSOCIATION, "Bab Souika, Tunis", "71 000 101", true, "collecte");
        Association sfax = association("Table Ouverte Sfax", "Route de Gremda, Sfax", "74 000 102", true, "repas");
        Association sousse = association("Sahel Solidaire", "Avenue de la Plage, Sousse", "73 000 103", true, "distribution");
        Association bizerte = association("Les Jardins de Bizerte", "Zarzouna, Bizerte", "72 000 104", true, "jardin");
        association("Main Tendue Gabès", "Centre-ville, Gabès", "75 000 105", false, "don");

        tunis.setProprietaireId("association1");

        besoin(tunis, "Boulangerie", 40, Urgence.ELEVEE, 3);
        besoin(tunis, "Produits laitiers", 25, Urgence.MOYENNE, 7);
        besoin(sfax, "Fruits et légumes", 60, Urgence.ELEVEE, 4);
        besoin(sousse, "Épicerie", 80, Urgence.MOYENNE, 14);
        besoin(sousse, "Plats préparés", 30, Urgence.ELEVEE, 2);
        besoin(bizerte, "Fruits et légumes", 20, Urgence.FAIBLE, 21);
        return List.of(tunis, sfax, sousse, bizerte);
    }

    private void attendreOffres(List<Association> a) {
        for (int essai = 1; essai <= 40; essai++) {
            try {
                Thread.sleep(10_000);
                Map<String, Long> offres = offerClient.getOffres().stream()
                        .collect(Collectors.toMap(OffreInfo::titre, OffreInfo::id, (x, y) -> x));
                if (offres.containsKey("Panier de légumes du marché")) {
                    transaction.executeWithoutResult(statut -> ajouterDons(a, offres));
                    log.info("Dons de démonstration ajoutés");
                    return;
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                log.info("MS01 n'est pas encore prêt (essai {})", essai);
            }
        }
    }

    private void ajouterDons(List<Association> a, Map<String, Long> offres) {
        don(offres.get("Panier de légumes du marché"), a.get(0), 12, 9, null, StatutDon.ACCEPTE, StatutDon.PLANIFIE, StatutDon.RECU);
        don(offres.get("Baguettes de la veille"), a.get(0), 30, 6, null, StatutDon.ACCEPTE, StatutDon.PLANIFIE, StatutDon.RECU);
        don(offres.get("Oranges du Cap Bon"), a.get(1), 45, 12, null, StatutDon.ACCEPTE, StatutDon.PLANIFIE, StatutDon.RECU);
        don(offres.get("Panier d'épicerie solidaire"), a.get(2), 20, 15, null, StatutDon.ACCEPTE, StatutDon.PLANIFIE, StatutDon.RECU);
        don(offres.get("Tomates mûres pour coulis"), a.get(1), 8, 2, null, StatutDon.ACCEPTE);
        don(offres.get("Couscous aux légumes"), a.get(2), 6, 1, "Portions déjà réservées pour ce soir", StatutDon.REFUSE);
        don(offres.get("Salades et herbes fraîches"), a.get(3), 5, 0, null);
        don(offres.get("Oranges du Cap Bon"), a.get(3), 10, 0, null);
    }

    private Association association(String nom, String adresse, String telephone, boolean verifiee, String photo) {
        return associations.save(Association.builder().nom(nom).adresse(adresse).telephone(telephone)
                .verifiee(verifiee).urlImage("/images/" + photo + ".jpg").build());
    }

    private void besoin(Association a, String categorie, int quantite, Urgence urgence, int jours) {
        besoins.save(Besoin.builder().association(a).categorie(categorie).quantite(quantite)
                .urgence(urgence).dateLimite(LocalDate.now().plusDays(jours)).build());
    }

    /** Rejoue les changements de statut d'un don, du plus ancien au plus récent, avec leur historique. */
    private void don(Long offreId, Association a, int quantite, int ilYaJours, String motif, StatutDon... etapes) {
        LocalDateTime date = LocalDateTime.now().minusDays(ilYaJours).minusHours(2);
        Don d = new Don();
        d.setOffreId(offreId);
        d.setAssociation(a);
        d.setQuantite(quantite);
        d.setDateDemande(date);
        d.setMotifRefus(motif);
        tracer(d, null, StatutDon.DEMANDE, date);
        for (StatutDon etape : etapes) {
            StatutDon ancien = d.getStatut();
            date = date.plusMinutes(40);
            if (etape == StatutDon.PLANIFIE) {
                d.setCreneau(CreneauRetrait.builder().don(d).dateDebut(date.plusMinutes(30)).dateFin(date.plusMinutes(90)).confirme(true).build());
            }
            if (etape == StatutDon.RECU) {
                d.setDateReception(date);
            }
            tracer(d, ancien, etape, date);
        }
        dons.save(d);
    }

    private void tracer(Don d, StatutDon ancien, StatutDon nouveau, LocalDateTime date) {
        d.setStatut(nouveau);
        d.getHistorique().add(HistoriqueDon.builder().don(d).ancienStatut(ancien).nouveauStatut(nouveau).dateChangement(date).build());
    }
}
