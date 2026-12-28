
package tn.esprit.refood.offers.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import tn.esprit.refood.offers.dto.CommandeResponseDTO;
import tn.esprit.refood.offers.dto.OffreRequestDTO;
import tn.esprit.refood.offers.dto.OffreResponseDTO;
import tn.esprit.refood.offers.entity.Offre;
import tn.esprit.refood.offers.mapper.CommandeMapper;
import tn.esprit.refood.offers.mapper.OffreMapper;
import tn.esprit.refood.offers.service.CategorieService;
import tn.esprit.refood.offers.service.CommandeService;
import tn.esprit.refood.offers.service.OffreService;

import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Contrôleur REST pour la gestion des offres.
 * 
 * Ce contrôleur expose les endpoints HTTP pour manipuler les offres de l'application REFOOD.
 * Il suit le pattern REST et utilise Swagger pour la documentation de l'API.
 * 
 * @RestController : Indique que cette classe est un contrôleur Spring MVC où chaque méthode
 *                  retourne un objet domaine au lieu d'une vue. Les réponses sont automatiquement
 *                  converties en JSON.
 * @RequestMapping : Définit le chemin de base pour tous les endpoints de ce contrôleur (/offres).
 * @Tag : Annotation Swagger pour regrouper les endpoints dans la documentation UI.
 */
@RestController
@RequestMapping("/offres")
@Tag(name = "Offres", description = "Gestion des offres REFOOD")
public class OffreController {

    private final OffreService offreService;
    private final OffreMapper offreMapper;
    private final CategorieService categorieService;
    private final CommandeService commandeService;
    private final CommandeMapper commandeMapper;

    /**
     * Constructeur pour l'injection de dépendances.
     */
    public OffreController(OffreService offreService, OffreMapper offreMapper, CategorieService categorieService,
                           CommandeService commandeService, CommandeMapper commandeMapper) {
        this.offreService = offreService;
        this.offreMapper = offreMapper;
        this.categorieService = categorieService;
        this.commandeService = commandeService;
        this.commandeMapper = commandeMapper;
    }

    /**
     * Créer une nouvelle offre.
     */
    @PostMapping
    @Operation(summary = "Créer une offre")
    @PreAuthorize("hasAnyRole('COMMERCANT','ADMIN')")
    public ResponseEntity<OffreResponseDTO> createOffre(
            @Valid @RequestBody OffreRequestDTO offreRequestDTO,
            Authentication authentication) {

        Offre offre = offreMapper.toEntity(offreRequestDTO);

        offre.setCommercantId(authentication.getName());

        if (offreRequestDTO.getCategorieId() != null) {
            offre.setCategorie(categorieService.getCategorieById(offreRequestDTO.getCategorieId()));
        }
        Offre createdOffre = offreService.createOffre(offre);
        OffreResponseDTO responseDTO = offreMapper.toResponseDTO(createdOffre);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(responseDTO);
    }

    /**
     * Récupérer une offre par son identifiant.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Récupérer une offre par ID")
    public ResponseEntity<OffreResponseDTO> getOffreById(
            @PathVariable Long id) {

        Offre offre = offreService.getOffreById(id);
        OffreResponseDTO responseDTO = offreMapper.toResponseDTO(offre);

        return ResponseEntity.ok(responseDTO);
    }

    /**
     * Récupérer toutes les offres disponibles.
     */
    @GetMapping
    @Operation(summary = "Récupérer toutes les offres")
    public ResponseEntity<List<OffreResponseDTO>> getAllOffres() {

        List<Offre> offres = offreService.getAllOffres();
        List<OffreResponseDTO> responseDTOs = offres.stream()
                .map(offreMapper::toResponseDTO)
                .collect(Collectors.toList());

        return ResponseEntity.ok(responseDTOs);
    }

    /**
     * Offres à sauver vite : celles qui expirent dans les prochains jours (2 par défaut).
     */
    @GetMapping("/a-sauver")
    @Operation(summary = "Offres à sauver vite", description = "Offres disponibles qui expirent bientôt, la plus urgente en premier")
    public List<OffreResponseDTO> getOffresASauver(@RequestParam(defaultValue = "2") int jours) {
        return offreService.getOffresASauver(jours).stream().map(offreMapper::toResponseDTO).toList();
    }

    /**
     * Mettre à jour une offre existante.
     */
    @PutMapping("/{id}")
    @Operation(summary = "Modifier une offre")
    @PreAuthorize("hasAnyRole('COMMERCANT','ADMIN')")
    public ResponseEntity<OffreResponseDTO> updateOffre(
            @PathVariable Long id,
            @Valid @RequestBody OffreRequestDTO offreRequestDTO) {

        Offre offre = offreMapper.toEntity(offreRequestDTO);
        Offre updatedOffre = offreService.updateOffre(id, offre);
        OffreResponseDTO responseDTO = offreMapper.toResponseDTO(updatedOffre);

        return ResponseEntity.ok(responseDTO);
    }

    /**
     * Réserver une quantité d'une offre (appelé par MS04 lors de l'acceptation d'un don).
     */
    @PostMapping("/{id}/reserve")
    @Operation(summary = "Réserver une quantité d'offre")
    @PreAuthorize("hasAnyRole('COMMERCANT','ADMIN','ASSOCIATION')")
    public ResponseEntity<OffreResponseDTO> reserverOffre(
            @PathVariable Long id,
            @RequestParam Integer quantite) {

        Offre offre = offreService.reserver(id, quantite);
        return ResponseEntity.ok(offreMapper.toResponseDTO(offre));
    }

    /**
     * Libérer une quantité réservée d'une offre.
     */
    @PostMapping("/{id}/release")
    @Operation(summary = "Libérer une quantité réservée")
    @PreAuthorize("hasAnyRole('COMMERCANT','ADMIN','ASSOCIATION')")

    public ResponseEntity<OffreResponseDTO> libererOffre(
            @PathVariable Long id,
            @RequestParam Integer quantite) {

        Offre offre = offreService.liberer(id, quantite);
        return ResponseEntity.ok(offreMapper.toResponseDTO(offre));
    }

    /** Un citoyen commande une offre payante : MS01 calcule le montant et retire la quantité du stock. */
    @PostMapping("/{id}/commander")
    @Operation(summary = "Commander une offre payante", description = "Crée une commande EN_ATTENTE. 409 si l'offre est un don, n'est plus disponible ou si le stock est insuffisant.")
    @PreAuthorize("hasRole('CITOYEN')")
    public ResponseEntity<CommandeResponseDTO> commander(@PathVariable Long id, @RequestParam Integer quantite, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(commandeMapper.toResponseDTO(commandeService.commander(id, quantite, authentication.getName())));
    }

    /**
     * Supprimer une offre.
     * 
     * @DeleteMapping : Mappe les requêtes HTTP DELETE pour la suppression.
     * 
     * Retourne 204 NO CONTENT (sans corps) car la ressource n'existe plus.
     * C'est la réponse standard REST pour une suppression réussie.
     * 
     * Note : En production, on préfère souvent une suppression logique (soft delete)
     * en ajoutant un champ 'deleted' ou 'actif' plutôt qu'une suppression physique.
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une offre")
    @PreAuthorize("hasAnyRole('COMMERCANT','ADMIN')")
    public ResponseEntity<Void> deleteOffre(
            @PathVariable Long id) {

        offreService.deleteOffre(id);

        return ResponseEntity.noContent().build();
    }
}
