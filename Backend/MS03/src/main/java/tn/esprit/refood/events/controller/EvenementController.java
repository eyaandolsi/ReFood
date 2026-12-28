package tn.esprit.refood.events.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import tn.esprit.refood.events.domain.StatutEvenement;
import tn.esprit.refood.events.domain.TypeEvenement;
import tn.esprit.refood.events.dto.EvenementRequest;
import tn.esprit.refood.events.dto.EvenementResponse;
import tn.esprit.refood.events.dto.InscriptionResponse;
import tn.esprit.refood.events.service.EvenementService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/events")
@Tag(name = "Événements", description = "Événements solidaires et inscriptions")
public class EvenementController {
    private final EvenementService service;

    public EvenementController(EvenementService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ASSOCIATION','ADMIN')")
    public EvenementResponse create(@Valid @RequestBody EvenementRequest request) {
        return EvenementResponse.from(service.create(request.toEntity()));
    }

    @GetMapping
    public List<EvenementResponse> findAll(
            @RequestParam(required = false) TypeEvenement type,
            @RequestParam(required = false) StatutEvenement statut) {
        return service.findAll(type, statut).stream().map(EvenementResponse::from).toList();
    }

    @GetMapping("/{id}")
    public EvenementResponse findById(@PathVariable Long id) {
        return EvenementResponse.from(service.findById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ASSOCIATION','ADMIN')")
    public EvenementResponse update(@PathVariable Long id, @Valid @RequestBody EvenementRequest request) {
        return EvenementResponse.from(service.update(id, request.toEntity()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ASSOCIATION','ADMIN')")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('ASSOCIATION','ADMIN')")
    public EvenementResponse publier(@PathVariable Long id) {
        return EvenementResponse.from(service.publier(id));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ASSOCIATION','ADMIN')")
    public EvenementResponse annuler(@PathVariable Long id) {
        return EvenementResponse.from(service.annuler(id));
    }

    @PatchMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('ASSOCIATION','ADMIN')")
    public EvenementResponse cloturer(@PathVariable Long id) {
        return EvenementResponse.from(service.cloturer(id));
    }

    @PostMapping("/{id}/registrations")
    @ResponseStatus(HttpStatus.CREATED)
    public InscriptionResponse inscrire(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String participantId = body.get("participantId");
        if (participantId == null || participantId.isBlank()) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "participantId est obligatoire");
        }
        return InscriptionResponse.from(service.inscrire(id, participantId));
    }

    @GetMapping("/{id}/liste-attente")
    @Operation(summary = "Liste d'attente", description = "Participants en attente d'une place, dans l'ordre d'arrivée")
    public List<InscriptionResponse> listeAttente(@PathVariable Long id) {
        return service.listeAttente(id);
    }

    @DeleteMapping("/{id}/registrations/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void annulerInscription(@PathVariable Long id,
                                   @RequestParam String participantId) {
        service.annulerInscription(id, participantId);
    }
}
