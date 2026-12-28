package tn.esprit.refood.recipes.service;

import feign.FeignException;
import tn.esprit.refood.recipes.client.OffreInfo;
import tn.esprit.refood.recipes.client.OffreRequest;
import tn.esprit.refood.recipes.client.OfferClient;
import tn.esprit.refood.recipes.dto.SellRequest;
import tn.esprit.refood.recipes.exception.ResourceNotFoundException;
import tn.esprit.refood.recipes.model.Difficulte;
import tn.esprit.refood.recipes.exception.ServiceIndisponibleException;
import tn.esprit.refood.recipes.model.IngredientRecette;
import tn.esprit.refood.recipes.model.ProduitGardeManger;
import tn.esprit.refood.recipes.model.Recette;
import tn.esprit.refood.recipes.repository.IngredientRepository;
import tn.esprit.refood.recipes.repository.ProduitGardeMangerRepository;
import tn.esprit.refood.recipes.repository.RecetteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import tn.esprit.refood.recipes.dto.ListeCourses;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class RecetteService {

    private final RecetteRepository recetteRepository;
    private final IngredientRepository ingredientRepository;
    private final ProduitGardeMangerRepository produitRepository;
    private final RecetteEventPublisher eventPublisher;
    private final OfferClient offerClient;

    public RecetteService(RecetteRepository recetteRepository,
                          IngredientRepository ingredientRepository,
                          ProduitGardeMangerRepository produitRepository,
                          RecetteEventPublisher eventPublisher,
                          OfferClient offerClient) {
        this.recetteRepository = recetteRepository;
        this.ingredientRepository = ingredientRepository;
        this.produitRepository = produitRepository;
        this.eventPublisher = eventPublisher;
        this.offerClient = offerClient;
    }

    @Transactional(readOnly = true)
    public List<Recette> lister(String titre, Difficulte difficulte, Integer tempsMax) {
        if (titre != null && !titre.isBlank()) {
            return recetteRepository.findByTitreContainingIgnoreCase(titre);
        }
        if (difficulte != null) {
            return recetteRepository.findByDifficulte(difficulte);
        }
        if (tempsMax != null) {
            return recetteRepository.findByTempsPreparationLessThanEqual(tempsMax);
        }
        return recetteRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Recette trouver(Long id) {
        return recetteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Recette introuvable : " + id));
    }

    public Recette creer(Recette recette) {
        recette.setId(null);
        resoudreIngredients(recette);
        Recette saved = recetteRepository.save(recette);
        eventPublisher.publishRecipeCreated(saved);
        return saved;
    }

    public Recette modifier(Long id, Recette donnees) {
        Recette existante = trouver(id);
        existante.setTitre(donnees.getTitre());
        existante.setInstructions(donnees.getInstructions());
        existante.setTempsPreparation(donnees.getTempsPreparation());
        existante.setDifficulte(donnees.getDifficulte());
        existante.setUrlImage(donnees.getUrlImage());
        existante.setIngredients(donnees.getIngredients());
        resoudreIngredients(existante);
        return recetteRepository.save(existante);
    }

    public void supprimer(Long id) {
        recetteRepository.delete(trouver(id));
    }

    /**
     * Met la recette en vente : appelle MS01 (synchrone via Feign) pour créer
     * l'offre correspondante, puis memorise l'offreId sur la recette.
     * Si MS01 est indisponible ou refuse, la vente echoue et rien n'est sauvegarde.
     */
    public OffreInfo vendre(Long id, SellRequest request) {
        if (!"OFFRE_PAYANTE".equals(request.typeOffre()) && !"OFFRE_GRATUITE".equals(request.typeOffre())) {
            throw new IllegalArgumentException("typeOffre doit etre OFFRE_PAYANTE ou OFFRE_GRATUITE");
        }
        Recette recette = trouver(id);
        if (recette.getOffreId() != null) {
            throw new IllegalStateException("Cette recette est deja en vente (offre " + recette.getOffreId() + ")");
        }

        OffreRequest offreRequest = new OffreRequest(
                recette.getTitre(),
                "Recette : " + recette.getInstructions(),
                request.dateExpiration(),
                request.quantite(),
                request.typeOffre(),
                request.categorieId());

        OffreInfo offre;
        try {
            offre = offerClient.createOffre(offreRequest);
        } catch (FeignException e) {
            if (e.status() < 0 || e.status() == 503) {
                throw new ServiceIndisponibleException(
                        "Le service des offres (MS01) est indisponible, réessayez plus tard", e);
            }
            throw new IllegalStateException("MS01 a refusé la création de l'offre (HTTP " + e.status() + ")", e);
        }

        recette.setOffreId(offre.getId());
        recetteRepository.save(recette);
        eventPublisher.publishRecipeSold(recette, offre.getId(), request.typeOffre(), request.quantite());
        return offre;
    }

    /**
     * Recommande des recettes a partir du garde-manger de l'utilisateur.
     * Les produits proches de la peremption sont prioritaires dans le calcul.
     * Retourne les recettes triees par score decroissant (score > 0 uniquement).
     */
    @Transactional(readOnly = true)
    public List<RecetteScore> recommander(String utilisateurId, boolean prioriteAntiGaspi) {
        List<ProduitGardeManger> produits =
                produitRepository.findByUtilisateurIdOrderByDatePeremptionAsc(utilisateurId);

        Set<Long> ingredientIds = produits.stream()
                .filter(p -> p.getIngredient() != null)
                .filter(p -> !prioriteAntiGaspi || p.estProchePeremption())
                .map(p -> p.getIngredient().getId())
                .collect(Collectors.toSet());

        return recetteRepository.findAll().stream()
                .map(r -> new RecetteScore(r, r.scoreCorrespondance(ingredientIds)))
                .filter(rs -> rs.score() > 0)
                .sorted(Comparator.comparingInt(RecetteScore::score).reversed())
                .toList();
    }

    /**
     * Compare les ingrédients de la recette avec le garde-manger de l'utilisateur.
     * Un produit périmé ne compte pas comme disponible.
     */
    @Transactional(readOnly = true)
    public ListeCourses listeCourses(Long recetteId, String utilisateurId) {
        Recette recette = trouver(recetteId);
        Map<Long, ProduitGardeManger> disponibles = new HashMap<>();
        for (ProduitGardeManger p : produitRepository.findByUtilisateurIdOrderByDatePeremptionAsc(utilisateurId)) {
            boolean perime = p.getDatePeremption() != null && p.getDatePeremption().isBefore(LocalDate.now());
            if (p.getIngredient() != null && !perime) {
                disponibles.putIfAbsent(p.getIngredient().getId(), p);
            }
        }
        List<ListeCourses.Article> aAcheter = new ArrayList<>();
        List<ListeCourses.Article> presents = new ArrayList<>();
        for (IngredientRecette ir : recette.getIngredients()) {
            ProduitGardeManger produit = disponibles.get(ir.getIngredient().getId());
            (produit == null ? aAcheter : presents).add(new ListeCourses.Article(
                    ir.getIngredient().getNom(), ir.getQuantite(), ir.getUnite(),
                    produit != null && produit.estProchePeremption()));
        }
        return new ListeCourses(recette.getId(), recette.getTitre(),
                recette.scoreCorrespondance(disponibles.keySet()), aAcheter, presents);
    }

    /** Recette + son score de correspondance (0-100). */
    public record RecetteScore(Recette recette, int score) {
    }

    /** Rattache chaque IngredientRecette a un Ingredient existant en base (par id). */
    private void resoudreIngredients(Recette recette) {
        for (IngredientRecette ir : recette.getIngredients()) {
            if (ir.getIngredient() == null || ir.getIngredient().getId() == null) {
                throw new IllegalArgumentException("Chaque ingredient de la recette doit contenir l'id d'un ingredient existant");
            }
            Long ingredientId = ir.getIngredient().getId();
            ir.setIngredient(ingredientRepository.findById(ingredientId)
                    .orElseThrow(() -> new ResourceNotFoundException("Ingredient introuvable : " + ingredientId)));
            ir.setRecette(recette);
        }
    }
}