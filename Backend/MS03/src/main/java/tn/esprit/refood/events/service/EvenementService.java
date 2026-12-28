package tn.esprit.refood.events.service;

import feign.FeignException;
import tn.esprit.refood.events.dto.InscriptionResponse;
import tn.esprit.refood.events.client.AssociationClient;
import tn.esprit.refood.events.client.AssociationInfo;
import tn.esprit.refood.events.domain.Evenement;
import tn.esprit.refood.events.domain.Inscription;
import tn.esprit.refood.events.domain.StatutEvenement;
import tn.esprit.refood.events.domain.StatutInscription;
import tn.esprit.refood.events.domain.TypeEvenement;
import tn.esprit.refood.events.repository.EvenementRepository;
import tn.esprit.refood.events.repository.InscriptionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@Transactional
public class EvenementService {
    private final EvenementRepository repository;
    private final InscriptionRepository inscriptionRepository;
    private final EvenementEventPublisher eventPublisher;
    private final AssociationClient associationClient;

    public EvenementService(EvenementRepository repository,
                            InscriptionRepository inscriptionRepository,
                            EvenementEventPublisher eventPublisher,
                            AssociationClient associationClient) {
        this.repository = repository;
        this.inscriptionRepository = inscriptionRepository;
        this.eventPublisher = eventPublisher;
        this.associationClient = associationClient;
    }

    public Evenement create(Evenement evenement) {
        validate(evenement);
        verifierAssociation(evenement.getAssociationId());
        evenement.setStatut(StatutEvenement.BROUILLON);
        Evenement saved = repository.save(evenement);
        eventPublisher.publishEventCreated(saved);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Evenement> findAll(TypeEvenement type, StatutEvenement statut) {
        if (type != null && statut != null) return repository.findByTypeAndStatut(type, statut);
        if (type != null) return repository.findByType(type);
        if (statut != null) return repository.findByStatut(statut);
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Evenement findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Evenement introuvable"));
    }

    @Transactional(readOnly = true)
    public List<InscriptionResponse> listeAttente(Long id) {
        return findById(id).listeAttente().stream().map(InscriptionResponse::from).toList();
    }

    public Evenement update(Long id, Evenement values) {
        Evenement evenement = findById(id);
        validate(values);
        if (!Objects.equals(values.getAssociationId(), evenement.getAssociationId())) {
            verifierAssociation(values.getAssociationId());
        }
        evenement.setTitre(values.getTitre());
        evenement.setType(values.getType());
        evenement.setAssociationId(values.getAssociationId());
        evenement.setDescription(values.getDescription());
        evenement.setLieu(values.getLieu());
        evenement.setDateDebut(values.getDateDebut());
        evenement.setDateFin(values.getDateFin());
        evenement.setCapacite(values.getCapacite());
        evenement.setOrganisateurId(values.getOrganisateurId());
        if (values.getUrlImage() != null) {
            evenement.setUrlImage(values.getUrlImage());
        }
        return repository.save(evenement);
    }

    public void delete(Long id) {
        repository.delete(findById(id));
    }

    public Evenement publier(Long id) {
        Evenement evenement = findById(id);
        String ancien = evenement.getStatut() != null ? evenement.getStatut().name() : null;
        evenement.publier();
        Evenement saved = repository.save(evenement);
        eventPublisher.publishEventStatusChanged(saved, ancien);
        return saved;
    }

    public Evenement annuler(Long id) {
        Evenement evenement = findById(id);
        String ancien = evenement.getStatut() != null ? evenement.getStatut().name() : null;
        evenement.annuler();
        Evenement saved = repository.save(evenement);
        eventPublisher.publishEventStatusChanged(saved, ancien);
        return saved;
    }

    public Evenement cloturer(Long id) {
        Evenement evenement = findById(id);
        String ancien = evenement.getStatut() != null ? evenement.getStatut().name() : null;
        evenement.cloturer();
        Evenement saved = repository.save(evenement);
        eventPublisher.publishEventStatusChanged(saved, ancien);
        return saved;
    }

    public Inscription inscrire(Long evenementId, String participantId) {
        Evenement evenement = findById(evenementId);
        if (evenement.getStatut() == StatutEvenement.ANNULE
                || evenement.getStatut() == StatutEvenement.TERMINE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Les inscriptions sont fermees");
        }
        if (evenement.getInscriptions().stream()
                .anyMatch(i -> i.getParticipantId().equals(participantId)
                        && i.getStatut() != StatutInscription.ANNULEE)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Participant deja inscrit");
        }

        Inscription inscription = new Inscription();
        inscription.setParticipantId(participantId);
        inscription.setDateInscription(LocalDateTime.now());
        long places = evenement.getInscriptions().stream()
                .filter(i -> i.getStatut() == StatutInscription.INSCRIT).count();
        inscription.setStatut(places >= evenement.getCapacite()
                ? StatutInscription.EN_ATTENTE : StatutInscription.INSCRIT);
        evenement.addInscription(inscription);
        evenement.actualiserStatutCapacite();
        // L'événement est déjà suivi par la transaction : l'enregistrer ici créerait l'inscription en double
        return inscriptionRepository.saveAndFlush(inscription);
    }

    public void annulerInscription(Long evenementId, String participantId) {
        Evenement evenement = findById(evenementId);
        Inscription inscription = evenement.getInscriptions().stream()
                .filter(i -> i.getParticipantId().equals(participantId)
                        && i.getStatut() != StatutInscription.ANNULEE)
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inscription introuvable"));
        inscription.annuler();
        evenement.attribuerPlacesLibres(); // le premier de la liste d'attente passe automatiquement INSCRIT
        repository.save(evenement);
    }

    /**
     * Communication synchrone : l'association organisatrice doit exister et être vérifiée dans MS04.
     * Un événement sans association reste possible (organisé par l'administration).
     */
    private void verifierAssociation(Long associationId) {
        if (associationId == null) {
            return;
        }
        AssociationInfo association;
        try {
            association = associationClient.getAssociation(associationId);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Association introuvable : " + associationId);
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Le service des associations (MS04) est indisponible, réessayez plus tard");
        }
        if (!association.verifiee()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "L'association doit être vérifiée avant d'organiser un événement");
        }
    }

    private void validate(Evenement evenement) {
        if (evenement.getTitre() == null || evenement.getTitre().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le titre est obligatoire");
        }
        if (evenement.getCapacite() < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La capacite doit etre superieure a zero");
        }
        if (evenement.getDateDebut() == null || evenement.getDateFin() == null
                || !evenement.getDateFin().isAfter(evenement.getDateDebut())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Les dates de l'evenement sont invalides");
        }
    }
}
