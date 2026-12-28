package tn.esprit.refood.donations.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import tn.esprit.refood.donations.service.ImpactService;
import tn.esprit.refood.donations.dto.*;
import tn.esprit.refood.donations.service.AssociationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.core.Authentication;

import java.util.List;

@RestController
@RequestMapping("/associations")
@RequiredArgsConstructor
@Tag(name = "Associations")
public class AssociationController {

    private final AssociationService service;
    private final ImpactService impactService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer une association")
    @PreAuthorize("hasAnyRole('ASSOCIATION','ADMIN')")
    public AssociationResponse create(@Valid @RequestBody AssociationRequest req, Authentication auth) {
        boolean estAssociation = auth.getAuthorities().stream()
                .anyMatch(g -> g.getAuthority().equals("ROLE_ASSOCIATION"));
        return service.create(req, estAssociation ? auth.getName() : null);
    }

    @GetMapping
    @Operation(summary = "Lister les associations")
    public List<AssociationResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/annuaire")
    @Operation(summary = "Annuaire public des associations vérifiées")
    public List<AnnuaireResponse> annuaire() {
        return service.annuaire();
    }

    @GetMapping("/{id}/impact")
    @Operation(summary = "Bilan d'impact d'une association", description = "Dons reçus, quantité sauvée et estimation du CO2 évité")
    public ImpactResponse impact(@PathVariable Long id) {
        return impactService.calculer(id);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une association")
    public AssociationResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une association")
    @PreAuthorize("hasAnyRole('ASSOCIATION','ADMIN')")
    public AssociationResponse update(@PathVariable Long id, @Valid @RequestBody AssociationRequest req) {
        return service.update(id, req);
    }

    @PatchMapping("/{id}/verify")
    @Operation(summary = "Vérifier une association")
    @PreAuthorize("hasRole('ADMIN')")
    public AssociationResponse verifier(@PathVariable Long id) {
        return service.verifier(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une association")
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
