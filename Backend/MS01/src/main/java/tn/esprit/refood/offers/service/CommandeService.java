package tn.esprit.refood.offers.service;

import tn.esprit.refood.offers.entity.Commande;
import tn.esprit.refood.offers.entity.StatutCommande;

import java.util.List;

public interface CommandeService {
    Commande createCommande(Commande commande);
    Commande getCommandeById(Long id);

    /** Commande d'un citoyen : vérifie l'offre, calcule le montant et retire la quantité du stock. */
    Commande commander(Long offreId, Integer quantite, String clientId);

    /** Commandes de l'utilisateur : passées (citoyen) ou reçues sur ses offres (commerçant). */
    List<Commande> getMesCommandes(String utilisateur);

    /** Le client peut annuler tant que la commande est en attente ; le commerçant confirme, livre ou annule. */
    Commande changerStatut(Long id, StatutCommande statut, String utilisateur, boolean admin);

    /** Une commande n'est visible que par son client, le commerçant de l'offre et l'ADMIN. */
    Commande consulter(Long id, String utilisateur, boolean admin);

    List<Commande> getAllCommandes();
    Commande updateCommande(Long id, Commande commande);
    void deleteCommande(Long id);
}
