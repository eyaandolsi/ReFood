package tn.esprit.refood.donations.service;

import feign.FeignException;
import tn.esprit.refood.donations.client.OfferClient;
import tn.esprit.refood.donations.client.OffreInfo;
import tn.esprit.refood.donations.dto.*;
import tn.esprit.refood.donations.entity.*;
import tn.esprit.refood.donations.exception.ConflictException;
import tn.esprit.refood.donations.exception.ForbiddenException;
import tn.esprit.refood.donations.exception.ResourceNotFoundException;
import tn.esprit.refood.donations.exception.ServiceIndisponibleException;
import tn.esprit.refood.donations.repository.DonRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class DonService {

    private static final List<StatutDon> STATUTS_ACTIFS =
            List.of(StatutDon.DEMANDE, StatutDon.ACCEPTE, StatutDon.PLANIFIE);

    private final DonRepository repository;
    private final AssociationService associationService;
    private final DonEventPublisher eventPublisher;
    private final OfferClient offerClient;

    /** Demander un don (règle : seule une association vérifiée peut demander). */
    public DonResponse create(DonRequest req) {
        Association asso = associationService.getEntity(req.associationId());
        if (!asso.isVerifiee()) {
            throw new ForbiddenException("Seule une association vérifiée peut demander un don");
        }
        if (repository.existsByOffreIdAndAssociationIdAndStatutIn(req.offreId(), asso.getId(), STATUTS_ACTIFS)) {
            throw new ConflictException("Une demande est déjà en cours pour cette offre");
        }
        // Communication synchrone : vérifier l'offre auprès de MS01
        verifierOffreDisponible(req.offreId(), req.quantite());
        Don don = new Don();
        don.setOffreId(req.offreId());
        don.setAssociation(asso);
        don.setQuantite(req.quantite());
        don.setStatut(StatutDon.DEMANDE);
        don.setDateDemande(LocalDateTime.now());
        tracer(don, null);
        Don saved = repository.save(don);
        eventPublisher.publishDonationReceived(saved);
        return DonResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<DonResponse> findAll(Long associationId, StatutDon statut) {
        List<Don> dons;
        if (associationId != null) dons = repository.findByAssociationId(associationId);
        else if (statut != null) dons = repository.findByStatut(statut);
        else dons = repository.findAll();
        return dons.stream().map(DonResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public DonResponse findById(Long id) {
        return DonResponse.from(getEntity(id));
    }

    @Transactional(readOnly = true)
    public List<HistoriqueResponse> historique(Long id) {
        return getEntity(id).getHistorique().stream().map(HistoriqueResponse::from).toList();
    }

    public DonResponse accepter(Long id) {
        Don don = getEntity(id);
        StatutDon ancien = don.getStatut();
        don.accepter();
        tracer(don, ancien);
        // Communication synchrone : réserver la quantité auprès de MS01
        try {
            offerClient.reserve(don.getOffreId(), don.getQuantite());
        } catch (FeignException e) {
            throw erreurOffre("réserver", don.getOffreId(), e);
        }
        eventPublisher.publishDonationStatusChanged(don, ancien);
        return DonResponse.from(don);
    }

    public DonResponse refuser(Long id, String motif) {
        Don don = getEntity(id);
        StatutDon ancien = don.getStatut();
        don.refuser(motif);
        tracer(don, ancien);
        eventPublisher.publishDonationStatusChanged(don, ancien);
        return DonResponse.from(don);
    }

    public DonResponse marquerRecu(Long id) {
        Don don = getEntity(id);
        StatutDon ancien = don.getStatut();
        don.marquerRecu();
        tracer(don, ancien);
        eventPublisher.publishDonationStatusChanged(don, ancien);
        return DonResponse.from(don);
    }

    public DonResponse annuler(Long id) {
        Don don = getEntity(id);
        StatutDon ancien = don.getStatut();
        don.annuler();
        tracer(don, ancien);
        // Si le don était accepté/planifié, la quantité était réservée : on la libère auprès de MS01
        if (ancien == StatutDon.ACCEPTE || ancien == StatutDon.PLANIFIE) {
            try {
                offerClient.release(don.getOffreId(), don.getQuantite());
            } catch (FeignException e) {
                throw erreurOffre("libérer", don.getOffreId(), e);
            }
        }
        eventPublisher.publishDonationStatusChanged(don, ancien);
        return DonResponse.from(don);
    }

    /** Planifier un créneau de retrait (don ACCEPTE -> PLANIFIE). */
    public DonResponse planifier(Long id, CreneauRequest req) {
        if (!req.dateFin().isAfter(req.dateDebut())) {
            throw new ConflictException("La date de fin doit être postérieure à la date de début");
        }
        Don don = getEntity(id);
        StatutDon ancien = don.getStatut();
        don.planifier();
        don.setCreneau(CreneauRetrait.builder()
                .don(don).dateDebut(req.dateDebut()).dateFin(req.dateFin()).build());
        tracer(don, ancien);
        eventPublisher.publishDonationStatusChanged(don, ancien);
        return DonResponse.from(don);
    }

    public DonResponse confirmerCreneau(Long id) {
        Don don = getEntity(id);
        if (don.getCreneau() == null) {
            throw new ConflictException("Aucun créneau planifié pour ce don");
        }
        don.getCreneau().confirmer();
        return DonResponse.from(don);
    }

    public void delete(Long id) {
        repository.delete(getEntity(id));
    }

    /**
     * Vérifie auprès de MS01 que l'offre existe, est disponible et a le stock suffisant.
     */
    private void verifierOffreDisponible(Long offreId, int quantite) {
        OffreInfo offre;
        try {
            offre = offerClient.getOffre(offreId);
        } catch (FeignException e) {
            throw erreurOffre("consulter", offreId, e);
        }
        if (!"DISPONIBLE".equals(offre.statutOffre())
                || offre.quantite() == null || offre.quantite() < quantite) {
            throw new ConflictException("L'offre n'est pas disponible en quantité suffisante");
        }
    }

    /** MS01 arrêté ou injoignable : 503 ; offre inexistante : 404 ; refus métier de MS01 : 409. */
    private RuntimeException erreurOffre(String action, Long offreId, FeignException e) {
        if (e.status() == 404) {
            return new ResourceNotFoundException("Offre", offreId);
        }
        if (e.status() < 0 || e.status() == 503) {
            return new ServiceIndisponibleException(
                    "Le service des offres (MS01) est indisponible, réessayez plus tard", e);
        }
        return new ConflictException("Impossible de " + action + " l'offre auprès du service MS01");
    }

    private void tracer(Don don, StatutDon ancien) {
        don.getHistorique().add(HistoriqueDon.builder()
                .don(don).ancienStatut(ancien).nouveauStatut(don.getStatut())
                .dateChangement(LocalDateTime.now()).build());
    }

    private Don getEntity(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Don", id));
    }
}
