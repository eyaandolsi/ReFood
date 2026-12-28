package tn.esprit.refood.recipes.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.Operation;
import tn.esprit.refood.recipes.dto.ListeCourses;
import tn.esprit.refood.recipes.client.OffreInfo;
import tn.esprit.refood.recipes.dto.SellRequest;
import tn.esprit.refood.recipes.model.Difficulte;
import tn.esprit.refood.recipes.model.Recette;
import tn.esprit.refood.recipes.service.RecetteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/recettes")

public class RecetteController {

    private final RecetteService service;

    public RecetteController(RecetteService service) {
        this.service = service;
    }

    /** GET /recettes?titre=...&difficulte=FACILE&tempsMax=30 */
    @GetMapping
    public List<Recette> lister(@RequestParam(required = false) String titre,
                                @RequestParam(required = false) Difficulte difficulte,
                                @RequestParam(required = false) Integer tempsMax) {
        return service.lister(titre, difficulte, tempsMax);
    }

    @GetMapping("/{id}")
    public Recette trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    /**
     * GET /recettes/recommandations?utilisateurId=u1&antiGaspi=true
     * Recettes triees par score de correspondance avec le garde-manger.
     * antiGaspi=true : ne considere que les produits proches de la peremption.
     */
    @GetMapping("/recommandations")
    public List<RecetteService.RecetteScore> recommander(@RequestParam String utilisateurId,
                                                         @RequestParam(defaultValue = "false") boolean antiGaspi) {
        return service.recommander(utilisateurId, antiGaspi);
    }

    /** GET /recettes/{id}/liste-courses?utilisateurId=u1 : ingrédients qui manquent dans le garde-manger. */
    @GetMapping("/{id}/liste-courses")
    @Operation(summary = "Liste de courses", description = "Ingrédients de la recette absents du garde-manger, et ceux déjà disponibles")
    public ListeCourses listeCourses(@PathVariable Long id, @RequestParam String utilisateurId) {
        return service.listeCourses(id, utilisateurId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public Recette creer(@Valid @RequestBody Recette recette) {
        return service.creer(recette);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Recette modifier(@PathVariable Long id, @Valid @RequestBody Recette recette) {
        return service.modifier(id, recette);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }

    /**
     * POST /recettes/{id}/sell
     * Met la recette en vente : cree une offre dans MS01 (synchrone).
     * Body: {"typeOffre":"OFFRE_PAYANTE","quantite":10,"dateExpiration":"2026-12-31","categorieId":1}
     */
    @PostMapping("/{id}/sell")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('COMMERCANT','ADMIN')")
    public OffreInfo vendre(@PathVariable Long id, @Valid @RequestBody SellRequest request) {
        return service.vendre(id, request);
    }
}