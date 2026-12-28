package tn.esprit.refood.offers.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tn.esprit.refood.offers.dto.CommandeRequestDTO;
import tn.esprit.refood.offers.dto.CommandeResponseDTO;
import tn.esprit.refood.offers.entity.Commande;
import tn.esprit.refood.offers.entity.StatutCommande;
import tn.esprit.refood.offers.mapper.CommandeMapper;
import tn.esprit.refood.offers.service.CommandeService;
import tn.esprit.refood.offers.service.OffreService;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Contrôleur REST pour la gestion des commandes.
 * 
 * Ce contrôleur gère les opérations CRUD sur les commandes.
 * Une commande est liée à une offre et peut avoir plusieurs paiements.
 * 
 * @RestController : Convertit automatiquement les retours en JSON.
 * @RequestMapping : Base path /commandes pour tous les endpoints.
 * @Tag : Documentation Swagger pour les commandes.
 */
@RestController
@RequestMapping("/commandes")
@Tag(name = "Commandes", description = "Gestion des commandes")
public class CommandeController {

    private final CommandeService commandeService;
    private final CommandeMapper commandeMapper;
    private final OffreService offreService;

    /**
     * Constructeur pour l'injection de dépendances.
     */
    public CommandeController(CommandeService commandeService, CommandeMapper commandeMapper, OffreService offreService) {
        this.commandeService = commandeService;
        this.commandeMapper = commandeMapper;
        this.offreService = offreService;
    }

    /** Commandes de l'utilisateur connecté : passées (citoyen) ou reçues sur ses offres (commerçant). */
    @GetMapping("/miennes")
    @Operation(summary = "Mes commandes", description = "Commandes passées par le citoyen, ou reçues par le commerçant sur ses offres")
    public List<CommandeResponseDTO> getMesCommandes(Authentication authentication) {
        return commandeService.getMesCommandes(authentication.getName()).stream().map(commandeMapper::toResponseDTO).toList();
    }

    /** Suivi : EN_ATTENTE -> CONFIRMEE -> LIVREE, ou ANNULEE (le stock est alors rendu). */
    @PatchMapping("/{id}/statut")
    @Operation(summary = "Changer le statut d'une commande", description = "Client : annuler une commande en attente. Commerçant de l'offre ou ADMIN : confirmer, livrer, annuler.")
    public CommandeResponseDTO changerStatut(@PathVariable Long id, @RequestParam StatutCommande statut, Authentication authentication) {
        return commandeMapper.toResponseDTO(commandeService.changerStatut(id, statut, authentication.getName(), estAdmin(authentication)));
    }

    private boolean estAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    /**
     * Créer une nouvelle commande.
     */
    @PostMapping
    @Operation(summary = "Créer une commande")
    public ResponseEntity<CommandeResponseDTO> createCommande(@Valid @RequestBody CommandeRequestDTO commandeRequestDTO, Authentication authentication) {
        Commande commande = commandeMapper.toEntity(commandeRequestDTO);
        commande.setClientId(authentication.getName());
        if (commandeRequestDTO.getOffreId() != null) {
            commande.setOffre(offreService.getOffreById(commandeRequestDTO.getOffreId()));
        }
        Commande createdCommande = commandeService.createCommande(commande);
        CommandeResponseDTO responseDTO = commandeMapper.toResponseDTO(createdCommande);
        return ResponseEntity.status(HttpStatus.CREATED).body(responseDTO);
    }

    /**
     * Récupérer une commande par son ID.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Récupérer une commande par ID")
    public ResponseEntity<CommandeResponseDTO> getCommandeById(@PathVariable Long id, Authentication authentication) {
        Commande commande = commandeService.consulter(id, authentication.getName(), estAdmin(authentication));
        CommandeResponseDTO responseDTO = commandeMapper.toResponseDTO(commande);
        return ResponseEntity.ok(responseDTO);
    }

    /**
     * Récupérer toutes les commandes.
     */
    @GetMapping
    @Operation(summary = "Récupérer toutes les commandes")
    @PreAuthorize("hasAnyRole('COMMERCANT','ADMIN')")
    public ResponseEntity<List<CommandeResponseDTO>> getAllCommandes() {
        List<Commande> commandes = commandeService.getAllCommandes();
        List<CommandeResponseDTO> responseDTOs = commandes.stream()
                .map(commandeMapper::toResponseDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responseDTOs);
    }

    /**
     * Mettre à jour une commande.
     */
    @PutMapping("/{id}")
    @Operation(summary = "Mettre à jour une commande")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CommandeResponseDTO> updateCommande(@PathVariable Long id, @Valid @RequestBody CommandeRequestDTO commandeRequestDTO) {
        Commande commande = commandeMapper.toEntity(commandeRequestDTO);
        Commande updatedCommande = commandeService.updateCommande(id, commande);
        CommandeResponseDTO responseDTO = commandeMapper.toResponseDTO(updatedCommande);
        return ResponseEntity.ok(responseDTO);
    }

    /**
     * Supprimer une commande.
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une commande")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteCommande(@PathVariable Long id) {
        commandeService.deleteCommande(id);
        return ResponseEntity.noContent().build();
    }
}
