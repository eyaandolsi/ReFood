package tn.esprit.refood.offers.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.refood.offers.entity.*;
import tn.esprit.refood.offers.repository.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Map;

/**
 * Données de démonstration, ajoutées une seule fois au démarrage.
 * Si la première offre existe déjà, on ne fait rien : relancer ne crée pas de doublon.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final String PREMIERE_OFFRE = "Panier de légumes du marché";
    private static final Map<String, Double> PRIX = Map.of(
            "Croissants et pains au chocolat", 0.6, "Yaourts nature, lot de 8", 2.4, "Fromage frais de la semaine", 3.5,
            "Lait demi-écrémé, pack de 6", 5.0, "Dattes Deglet Nour", 4.0);

    private final CategorieRepository categories;
    private final OffreRepository offres;
    private final CommandeRepository commandes;
    private final PaiementRepository paiements;

    public DataInitializer(CategorieRepository categories, OffreRepository offres,
                           CommandeRepository commandes, PaiementRepository paiements) {
        this.categories = categories;
        this.offres = offres;
        this.commandes = commandes;
        this.paiements = paiements;
    }

    @Override
    @Transactional
    public void run(String... args) {
        fixerPrix();
        if (offres.existsByTitre(PREMIERE_OFFRE)) {
            return;
        }
        Categorie fruits = categorie("Fruits et légumes", "Fruits et légumes de saison, parfois trop mûrs ou mal calibrés");
        Categorie pain = categorie("Boulangerie", "Pains, viennoiseries et pâtisseries du jour ou de la veille");
        Categorie lait = categorie("Produits laitiers", "Yaourts, fromages et laits proches de leur date limite");
        Categorie plats = categorie("Plats préparés", "Plats cuisinés du jour, à consommer rapidement");
        Categorie epicerie = categorie("Épicerie", "Conserves, pâtes, riz et produits secs");

        offre(PREMIERE_OFFRE, "Courgettes, poivrons, carottes et navets invendus du marché. Environ 3 kg par panier.", 20, 60, false, fruits, "legumes");
        offre("Baguettes de la veille", "Baguettes d'hier, idéales grillées, en pain perdu ou en chapelure.", 40, 34, false, pain, "baguettes");
        Offre croissants = offre("Croissants et pains au chocolat", "Viennoiseries du matin, vendues à petit prix en fin de journée.", 24, 36, true, pain, "croissants");
        offre("Oranges du Cap Bon", "Oranges un peu abîmées en surface mais très juteuses. Parfaites en jus.", 60, 24 * 6, false, fruits, "oranges");
        Offre yaourts = offre("Yaourts nature, lot de 8", "Date limite proche, chaîne du froid respectée. À garder au réfrigérateur.", 30, 44, true, lait, "yaourt");
        offre("Fromage frais de la semaine", "Fromage frais en barquette de 250 g, à consommer sous trois jours.", 15, 24 * 3, true, lait, "fromage");
        offre("Couscous aux légumes", "Portions du service de midi, prêtes à réchauffer.", 12, 32, false, plats, "couscous");
        offre("Tomates mûres pour coulis", "Tomates bien mûres, à cuisiner sans attendre. Cagettes de 5 kg.", 18, 24 * 2 + 6, false, fruits, "tomates");
        offre("Lait demi-écrémé, pack de 6", "Emballage abîmé, produit intact. Date limite dans dix jours.", 22, 24 * 10, true, lait, "lait");
        offre("Panier d'épicerie solidaire", "Pâtes, riz, pois chiches et concentré de tomate. Date de durabilité minimale proche.", 25, 24 * 45, false, epicerie, "epicerie");
        Offre dattes = offre("Dattes Deglet Nour", "Branchettes déclassées pour leur taille, goût intact. Barquettes de 500 g.", 35, 24 * 60, true, epicerie, "dattes");
        offre("Salades et herbes fraîches", "Laitues, persil et coriandre de la veille, à rafraîchir dans l'eau froide.", 16, 40, false, fruits, "marche");

        fixerPrix();
        commande(croissants, 10, "salma.b", 1, StatutCommande.CONFIRMEE, ModePaiement.ESPECES, StatutPaiement.VALIDE);
        commande(yaourts, 2, "youssef.k", 3, StatutCommande.LIVREE, ModePaiement.CARTE_BANCAIRE, StatutPaiement.VALIDE);
        commande(dattes, 3, "ines.m", 0, StatutCommande.EN_ATTENTE, ModePaiement.CARTE_BANCAIRE, StatutPaiement.EN_ATTENTE);
    }

    /** Prix unitaires (en dinars) des offres payantes de démonstration ; un prix déjà fixé n'est pas modifié. */
    private void fixerPrix() {
        offres.findAll().stream().filter(o -> o.getPrix() == null && o.getTypeOffre() == TypeOffre.OFFRE_PAYANTE && PRIX.containsKey(o.getTitre()))
                .forEach(o -> o.setPrix(PRIX.get(o.getTitre())));
    }

    private Categorie categorie(String nom, String description) {
        return categories.findByNom(nom).orElseGet(() -> {
            Categorie c = new Categorie();
            c.setNom(nom);
            c.setDescription(description);
            return categories.save(c);
        });
    }

    private Offre offre(String titre, String description, int quantite, int heures, boolean payante, Categorie categorie, String photo) {
        Offre o = new Offre();
        o.setTitre(titre);
        o.setDescription(description);
        o.setQuantite(quantite);
        o.setDateExpiration(Date.from(Instant.now().plus(heures, ChronoUnit.HOURS)));
        o.setTypeOffre(payante ? TypeOffre.OFFRE_PAYANTE : TypeOffre.OFFRE_GRATUITE);
        o.setStatutOffre(StatutOffre.DISPONIBLE);
        o.setCategorie(categorie);
        o.setCommercantId("commercant1");
        o.setUrlImage("/images/" + photo + ".jpg");
        return offres.save(o);
    }

    private void commande(Offre offre, int quantite, String client, int ilYaJours, StatutCommande statut, ModePaiement mode, StatutPaiement etat) {
        Date date = Date.from(Instant.now().minus(ilYaJours, ChronoUnit.DAYS));
        double montant = offre.getPrix() * quantite;
        Commande c = new Commande();
        c.setOffre(offre);
        c.setMontantTotal(montant);
        c.setQuantite(quantite);
        c.setClientId(client);
        c.setDateCommande(date);
        c.setStatut(statut);
        commandes.save(c);
        Paiement p = new Paiement();
        p.setCommande(c);
        p.setMontant(montant);
        p.setDatePaiement(date);
        p.setMode(mode);
        p.setStatut(etat);
        paiements.save(p);
    }
}
