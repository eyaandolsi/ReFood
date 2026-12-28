package tn.esprit.refood.offers.service.impl;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.refood.offers.entity.Commande;
import tn.esprit.refood.offers.entity.Offre;
import tn.esprit.refood.offers.entity.StatutCommande;
import tn.esprit.refood.offers.entity.StatutOffre;
import tn.esprit.refood.offers.entity.TypeOffre;
import tn.esprit.refood.offers.exception.BadRequestException;
import tn.esprit.refood.offers.exception.InvalidOperationException;
import tn.esprit.refood.offers.exception.ResourceNotFoundException;
import tn.esprit.refood.offers.repository.CommandeRepository;
import tn.esprit.refood.offers.repository.OffreRepository;
import tn.esprit.refood.offers.service.CommandeService;
import tn.esprit.refood.offers.service.OfferEventPublisher;

import java.util.Date;
import java.util.List;

/**
 * Implémentation du service pour la gestion des commandes.
 * 
 * Ce service gère les opérations CRUD de base sur les commandes.
 * Une commande est liée à une offre et peut avoir plusieurs paiements.
 * 
 * @Service : Composant Spring géré par le conteneur IoC.
 * @Transactional : Gestion des transactions automatique.
 */
@Service
@Transactional
public class CommandeServiceImpl implements CommandeService {

    private final CommandeRepository commandeRepository;
    private final OffreRepository offreRepository;
    private final OfferEventPublisher offerEventPublisher;

    /**
     * Injection par constructeur.
     */
    public CommandeServiceImpl(CommandeRepository commandeRepository, OffreRepository offreRepository,
                               OfferEventPublisher offerEventPublisher) {
        this.commandeRepository = commandeRepository;
        this.offreRepository = offreRepository;
        this.offerEventPublisher = offerEventPublisher;
    }

    @Override
    public Commande commander(Long offreId, Integer quantite, String clientId) {
        if (quantite == null || quantite <= 0) {
            throw new BadRequestException("La quantité doit être supérieure à zéro");
        }
        Offre offre = offreAvecVerrou(offreId);
        if (offre.getTypeOffre() != TypeOffre.OFFRE_PAYANTE) {
            throw new InvalidOperationException("Cette offre est un don, réservé aux associations");
        }
        boolean perimee = offre.getDateExpiration() != null && offre.getDateExpiration().before(new Date());
        if (offre.getStatutOffre() != StatutOffre.DISPONIBLE || perimee) {
            throw new InvalidOperationException("Cette offre n'est plus disponible");
        }
        if (offre.getPrix() == null) {
            throw new InvalidOperationException("Le commerçant n'a pas encore fixé le prix de cette offre");
        }
        if (offre.getQuantite() < quantite) {
            throw new InvalidOperationException("Il ne reste que " + offre.getQuantite() + " unité(s) disponible(s)");
        }
        changerStock(offre, -quantite);

        Commande commande = new Commande();
        commande.setOffre(offre);
        commande.setClientId(clientId);
        commande.setQuantite(quantite);
        commande.setMontantTotal(Math.round(offre.getPrix() * quantite * 1000) / 1000.0); // au millime près
        commande.setDateCommande(new Date());
        commande.setStatut(StatutCommande.EN_ATTENTE);
        return commandeRepository.save(commande);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Commande> getMesCommandes(String utilisateur) {
        return commandeRepository.findByClientIdOrOffre_CommercantIdOrderByDateCommandeDesc(utilisateur, utilisateur);
    }

    @Override
    public Commande changerStatut(Long id, StatutCommande statut, String utilisateur, boolean admin) {
        Commande commande = consulter(id, utilisateur, admin);
        StatutCommande actuel = commande.getStatut();
        boolean permis = switch (statut) {
            case CONFIRMEE -> actuel == StatutCommande.EN_ATTENTE;
            case LIVREE -> actuel == StatutCommande.CONFIRMEE;
            case ANNULEE -> actuel == StatutCommande.EN_ATTENTE || (actuel == StatutCommande.CONFIRMEE && estVendeur(commande, utilisateur, admin));
            case EN_ATTENTE -> false;
        };
        if (statut != StatutCommande.ANNULEE && !estVendeur(commande, utilisateur, admin)) {
            throw new AccessDeniedException("Seul le commerçant peut confirmer ou livrer une commande");
        }
        if (!permis) {
            throw new InvalidOperationException("Impossible de passer de " + actuel + " à " + statut);
        }
        // Une commande annulée remet sa quantité en stock
        if (statut == StatutCommande.ANNULEE && commande.getOffre() != null && commande.getQuantite() != null) {
            changerStock(offreAvecVerrou(commande.getOffre().getId()), commande.getQuantite());
        }
        commande.setStatut(statut);
        return commandeRepository.save(commande);
    }

    @Override
    @Transactional(readOnly = true)
    public Commande consulter(Long id, String utilisateur, boolean admin) {
        Commande commande = getCommandeById(id);
        if (!utilisateur.equals(commande.getClientId()) && !estVendeur(commande, utilisateur, admin)) {
            throw new AccessDeniedException("Cette commande appartient à un autre utilisateur");
        }
        return commande;
    }

    private boolean estVendeur(Commande commande, String utilisateur, boolean admin) {
        return admin || (commande.getOffre() != null && utilisateur.equals(commande.getOffre().getCommercantId()));
    }

    private Offre offreAvecVerrou(Long id) {
        return offreRepository.findAvecVerrouById(id).orElseThrow(() -> new ResourceNotFoundException("Offre", id));
    }

    /** Stock vide : l'offre devient RESERVEE. Stock rendu : elle redevient DISPONIBLE. MS06 est prévenu du changement. */
    private void changerStock(Offre offre, int difference) {
        StatutOffre ancien = offre.getStatutOffre();
        offre.setQuantite(offre.getQuantite() + difference);
        if (offre.getQuantite() == 0 && ancien == StatutOffre.DISPONIBLE) {
            offre.setStatutOffre(StatutOffre.RESERVEE);
        } else if (offre.getQuantite() > 0 && ancien == StatutOffre.RESERVEE) {
            offre.setStatutOffre(StatutOffre.DISPONIBLE);
        }
        offreRepository.save(offre);
        if (offre.getStatutOffre() != ancien) {
            offerEventPublisher.publishOfferStatusChanged(offre, ancien);
        }
    }

    /**
     * Créer une nouvelle commande.
     */
    @Override
    public Commande createCommande(Commande commande) {
        if (commande == null) {
            throw new BadRequestException("La commande ne peut pas être null");
        }
        if (commande.getMontantTotal() == null || commande.getMontantTotal() <= 0) {
            throw new BadRequestException("Le montant total doit être positif");
        }
        return commandeRepository.save(commande);
    }

    /**
     * Récupérer une commande par son ID.
     */
    @Override
    @Transactional(readOnly = true)
    public Commande getCommandeById(Long id) {
        return commandeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Commande", id));
    }

    /**
     * Récupérer toutes les commandes.
     */
    @Override
    @Transactional(readOnly = true)
    public List<Commande> getAllCommandes() {
        return commandeRepository.findAll();
    }

    /**
     * Mettre à jour une commande.
     */
    @Override
    public Commande updateCommande(Long id, Commande commande) {
        if (commande == null) {
            throw new BadRequestException("Les données de la commande sont obligatoires");
        }
        
        Commande commandeExistante = getCommandeById(id);
        
        if (commande.getDateCommande() != null) {
            commandeExistante.setDateCommande(commande.getDateCommande());
        }
        if (commande.getMontantTotal() != null && commande.getMontantTotal() > 0) {
            commandeExistante.setMontantTotal(commande.getMontantTotal());
        }
        if (commande.getStatut() != null) {
            commandeExistante.setStatut(commande.getStatut());
        }
        if (commande.getOffre() != null) {
            commandeExistante.setOffre(commande.getOffre());
        }
        
        return commandeRepository.save(commandeExistante);
    }

    /**
     * Supprimer une commande.
     */
    @Override
    public void deleteCommande(Long id) {
        Commande commande = getCommandeById(id);
        commandeRepository.delete(commande);
    }
}
