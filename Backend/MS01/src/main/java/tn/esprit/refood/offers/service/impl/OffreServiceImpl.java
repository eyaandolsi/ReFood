
package tn.esprit.refood.offers.service.impl;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.esprit.refood.offers.entity.Offre;
import tn.esprit.refood.offers.entity.StatutOffre;
import tn.esprit.refood.offers.exception.BadRequestException;
import tn.esprit.refood.offers.exception.InvalidOperationException;
import tn.esprit.refood.offers.exception.ResourceNotFoundException;
import tn.esprit.refood.offers.repository.OffreRepository;
import tn.esprit.refood.offers.service.OffreService;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;

/**
 * Implémentation du service pour la gestion des offres.
 * 
 * Cette classe contient la logique métier pour les opérations sur les offres.
 * Elle utilise le repository pour accéder aux données et applique les règles métier.
 * 
 * @Service : Indique à Spring que cette classe est un composant de service.
 * @Transactional : Garantit que toutes les méthodes s'exécutent dans une transaction.
 *                Si une méthode lance une exception, la transaction est rollbackée.
 *                C'est essentiel pour la cohérence des données.
 */
@Service
@Transactional
public class OffreServiceImpl implements OffreService {

    // Repository pour l'accès aux données (couche DAO)
    private final OffreRepository offreRepository;
    private final tn.esprit.refood.offers.service.OfferEventPublisher offerEventPublisher;

    public OffreServiceImpl(OffreRepository offreRepository,
                            tn.esprit.refood.offers.service.OfferEventPublisher offerEventPublisher) {
        this.offreRepository = offreRepository;
        this.offerEventPublisher = offerEventPublisher;
    }

    /**
     * Créer une nouvelle offre.
     * 
     * Cette méthode valide les données avant de sauvegarder.
     * La validation au niveau service est importante car:
     * - Elle permet d'appliquer des règles métier complexes
     * - Elle évite de sauvegarder des données invalides en base
     * - Elle centralise la logique de validation
     * 
     * @throws IllegalArgumentException si les données sont invalides
     */
    @Override
    public Offre createOffre(Offre offre) {

        // Validation: l'offre ne peut pas être null
        if (offre == null) {
            throw new BadRequestException("L'offre ne peut pas être null");
        }

        // Validation: le titre et la description sont obligatoires
        if (offre.getTitre() == null || offre.getTitre().isBlank()) {
            throw new BadRequestException("Le titre est obligatoire");
        }
        if (offre.getDescription() == null || offre.getDescription().isBlank()) {
            throw new BadRequestException("La description est obligatoire");
        }

        // Valeurs par defaut si absentes (colonnes non-nullables)
        if (offre.getStatutOffre() == null) {
            offre.setStatutOffre(StatutOffre.DISPONIBLE);
        }
        if (offre.getTypeOffre() == null) {
            offre.setTypeOffre(tn.esprit.refood.offers.entity.TypeOffre.OFFRE_PAYANTE);
        }

        // Validation: la quantité doit être positive
        if (offre.getQuantite() == null || offre.getQuantite() < 0) {
            throw new BadRequestException(
                    "La quantité ne peut pas être négative"
            );
        }

        // Sauvegarde en base de données (la transaction est gérée par @Transactional)
        Offre saved = offreRepository.save(offre);

        // Publier l'événement pour MS06 (Food Intelligence)
        offerEventPublisher.publishOfferPublished(saved);

        return saved;
    }

    /**
     * Récupérer une offre par son ID.
     * 
     * @Transactional(readOnly = true) : Optimisation pour les lectures.
     * - Indique à Hibernate/JPA qu'il s'agit d'une opération en lecture seule
     * - Permet des optimisations de performance (pas de dirty checking)
     * - Évite de verrouiller inutilement les enregistrements
     * 
     * @throws IllegalArgumentException si l'offre n'existe pas
     */
    @Override
    @Transactional(readOnly = true)
    public Offre getOffreById(Long id) {

        return offreRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Offre", id)
                );
    }

    /**
     * Récupérer toutes les offres.
     * 
     * @Transactional(readOnly = true) : Optimisation pour les lectures.
     * 
     * Note: En production, cette méthode devrait inclure:
     * - De la pagination (pour éviter de charger trop de données)
     * - Des filtres (par statut, par catégorie, par date)
     */
    @Override
    @Transactional(readOnly = true)
    public List<Offre> getAllOffres() {

        return offreRepository.findAll();
    }

    /**
     * Mettre à jour une offre existante.
     * 
     * Cette méthode utilise le pattern "update by merge":
     * 1. Récupérer l'offre existante (pour s'assurer qu'elle existe)
     * 2. Mettre à jour les champs un par un (contrôle précis)
     * 3. Sauvegarder les modifications
     * 
     * Avantages par rapport à un simple save():
     * - On ne peut pas créer une nouvelle offre par erreur
     * - On contrôle exactement quels champs sont modifiés
     * - On peut ajouter des validations spécifiques par champ
     */
    @Override
    public Offre updateOffre(Long id, Offre nouvelleOffre) {

        // Récupérer l'offre existante (lance une exception si elle n'existe pas)
        Offre offreExistante = getOffreById(id);
        StatutOffre ancienStatut = offreExistante.getStatutOffre();

        // Validation des données
        if (nouvelleOffre == null) {
            throw new BadRequestException(
                    "Les données de l'offre sont obligatoires"
            );
        }

        // Mise à jour des champs (les champs non renseignes conservent leur valeur)
        if (nouvelleOffre.getTitre() != null) {
            offreExistante.setTitre(nouvelleOffre.getTitre());
        }
        if (nouvelleOffre.getDescription() != null) {
            offreExistante.setDescription(nouvelleOffre.getDescription());
        }
        if (nouvelleOffre.getTypeOffre() != null) {
            offreExistante.setTypeOffre(nouvelleOffre.getTypeOffre());
        }
        if (nouvelleOffre.getQuantite() != null) {
            offreExistante.setQuantite(nouvelleOffre.getQuantite());
        }
        if (nouvelleOffre.getDateExpiration() != null) {
            offreExistante.setDateExpiration(nouvelleOffre.getDateExpiration());
        }
        if (nouvelleOffre.getPrix() != null) {
            offreExistante.setPrix(nouvelleOffre.getPrix());
        }
        if (nouvelleOffre.getUrlImage() != null) {
            offreExistante.setUrlImage(nouvelleOffre.getUrlImage());
        }

        if (nouvelleOffre.getStatutOffre() != null) {
            offreExistante.setStatutOffre(nouvelleOffre.getStatutOffre());
        }

        // Sauvegarde des modifications
        Offre saved = offreRepository.save(offreExistante);
        if (saved.getStatutOffre() != ancienStatut) {
            offerEventPublisher.publishOfferStatusChanged(saved, ancienStatut);
        }
        return saved;
    }

    /**
     * Publier une offre (changer son statut à DISPONIBLE).
     * 
     * C'est une opération métier spécifique qui suit le workflow:
     * OFFRE créée -> PUBLIÉE (DISPONIBLE) -> RÉSERVÉE -> EXPIRÉE/ANNULÉE
     * 
     * On empêche de republier une offre annulée pour maintenir
     * la cohérence du workflow métier.
     */
    @Override
    public Offre publier(Long id) {

        Offre offre = getOffreById(id);
        StatutOffre ancien = offre.getStatutOffre();

        // Règle métier: on ne peut pas republier une offre annulée
        if (offre.getStatutOffre() == StatutOffre.ANNULEE) {
            throw new InvalidOperationException(
                    "Impossible de publier une offre annulée"
            );
        }

        // Changement de statut
        offre.setStatutOffre(StatutOffre.DISPONIBLE);

        Offre saved = offreRepository.save(offre);
        offerEventPublisher.publishOfferStatusChanged(saved, ancien);
        return saved;
    }

    /**
     * Réserver une quantité d'une offre.
     * 
     * Cette méthode implémente la logique de réservation:
     * 1. Vérifier que l'offre est disponible
     * 2. Vérifier qu'il y a assez de stock
     * 3. Déduire la quantité et changer le statut
     * 
     * Ces validations sont critiques pour éviter:
     * - Les réservations sur des offres non disponibles
     * - Les sur-réservations (réserver plus que le stock)
     */
    @Override
    public Offre reserver(Long id, Integer quantite) {

        Offre offre = getOffreById(id);
        StatutOffre ancien = offre.getStatutOffre();

        // Validation: la quantité doit être positive
        if (quantite == null || quantite <= 0) {
            throw new BadRequestException(
                    "La quantité doit être supérieure à zéro"
            );
        }

        // Règle métier: on ne peut réserver que des offres disponibles
        if (offre.getStatutOffre() != StatutOffre.DISPONIBLE) {
            throw new InvalidOperationException(
                    "Cette offre n'est pas disponible"
            );
        }

        // Règle métier: vérifier le stock disponible
        if (offre.getQuantite() < quantite) {
            throw new BadRequestException(
                    "Quantité disponible insuffisante"
            );
        }

        // Mise à jour du stock et du statut
        offre.setQuantite(offre.getQuantite() - quantite);
        offre.setStatutOffre(StatutOffre.RESERVEE);

        Offre saved = offreRepository.save(offre);
        offerEventPublisher.publishOfferStatusChanged(saved, ancien);
        return saved;
    }

    /**
     * Libérer une quantité réservée (annulation de réservation).
     * 
     * Cette méthode est utilisée quand une réservation est annulée.
     * Elle remet la quantité en stock et rend l'offre disponible à nouveau.
     * 
     * Note: Dans une implémentation plus avancée, on pourrait:
     * - Tracer qui a libéré la réservation
     * - Ajouter des logs d'audit
     * - Envoyer des notifications
     */
    @Override
    public Offre liberer(Long id, Integer quantite) {

        Offre offre = getOffreById(id);
        StatutOffre ancien = offre.getStatutOffre();

        // Validation: la quantité doit être positive
        if (quantite == null || quantite <= 0) {
            throw new BadRequestException(
                    "La quantité doit être supérieure à zéro"
            );
        }

        // Remise en stock et changement de statut
        offre.setQuantite(offre.getQuantite() + quantite);
        offre.setStatutOffre(StatutOffre.DISPONIBLE);

        Offre saved = offreRepository.save(offre);
        offerEventPublisher.publishOfferStatusChanged(saved, ancien);
        return saved;
    }

    /**
     * Désactiver une offre (changer son statut à ANNULEE).
     * 
     * Cette opération est utilisée pour annuler une offre.
     * Une fois annulée, l'offre ne peut plus être publiée (voir méthode publier).
     */
    @Override
    public Offre desactiver(Long id) {

        Offre offre = getOffreById(id);
        StatutOffre ancien = offre.getStatutOffre();

        offre.setStatutOffre(StatutOffre.ANNULEE);

        Offre saved = offreRepository.save(offre);
        offerEventPublisher.publishOfferStatusChanged(saved, ancien);
        return saved;
    }

    /**
     * Clôturer une offre (changer son statut à EXPIRÉE).
     * 
     * Cette opération est utilisée quand une offre expire
     * (date d'expiration dépassée ou stock épuisé).
     */
    @Override
    public Offre cloturer(Long id) {

        Offre offre = getOffreById(id);
        StatutOffre ancien = offre.getStatutOffre();

        offre.setStatutOffre(StatutOffre.EXPIREE);

        Offre saved = offreRepository.save(offre);
        offerEventPublisher.publishOfferStatusChanged(saved, ancien);
        return saved;
    }

    /**
     * Supprimer physiquement une offre de la base de données.
     * 
     * Cette méthode effectue une suppression physique (DELETE).
     * En production, on préfère souvent une suppression logique (soft delete)
     * en ajoutant un champ 'deleted' ou 'actif' pour:
     * - Garder un historique des offres
     * - Permettre la restauration en cas d'erreur
     * - Maintenir l'intégrité des données liées (commandes, paiements)
     * 
     * Note: La suppression supprimera aussi les commandes liées (cascade=ALL).
     */
    @Override
    public void deleteOffre(Long id) {

        Offre offre = getOffreById(id);

        offreRepository.delete(offre);
    }

    /** Offres à sauver : disponibles, pas encore expirées, et proches de leur date limite. */
    @Override
    @Transactional(readOnly = true)
    public List<Offre> getOffresASauver(int jours) {
        if (jours < 1 || jours > 30) {
            throw new BadRequestException("Le nombre de jours doit être compris entre 1 et 30");
        }
        Date maintenant = new Date();
        Date limite = Date.from(Instant.now().plus(jours, ChronoUnit.DAYS));
        return offreRepository
                .findByStatutOffreAndDateExpirationBeforeOrderByDateExpirationAsc(StatutOffre.DISPONIBLE, limite)
                .stream().filter(o -> o.getDateExpiration().after(maintenant)).toList();
    }

    /** Appelée chaque minute : une offre dont la date est passée n'est plus proposée. MS06 est prévenu par RabbitMQ. */
    @Override
    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public int expirerOffres() {
        List<Offre> perimees = offreRepository
                .findByStatutOffreAndDateExpirationBeforeOrderByDateExpirationAsc(StatutOffre.DISPONIBLE, new Date());
        perimees.forEach(o -> {
            o.setStatutOffre(StatutOffre.EXPIREE);
            offerEventPublisher.publishOfferStatusChanged(o, StatutOffre.DISPONIBLE);
        });
        return perimees.size();
    }
}
