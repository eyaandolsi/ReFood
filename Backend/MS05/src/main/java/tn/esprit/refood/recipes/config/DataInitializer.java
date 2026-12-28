package tn.esprit.refood.recipes.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.refood.recipes.model.*;
import tn.esprit.refood.recipes.repository.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Données de démonstration, ajoutées une seule fois au démarrage.
 * Si la première recette existe déjà, on ne fait rien : relancer ne crée pas de doublon.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final String PREMIERE_RECETTE = "Lablabi au pain rassis";

    private final RecetteRepository recettes;
    private final IngredientRepository ingredients;
    private final ProduitGardeMangerRepository gardeManger;
    private final FavoriRepository favoris;

    public DataInitializer(RecetteRepository recettes, IngredientRepository ingredients,
                           ProduitGardeMangerRepository gardeManger, FavoriRepository favoris) {
        this.recettes = recettes;
        this.ingredients = ingredients;
        this.gardeManger = gardeManger;
        this.favoris = favoris;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (recettes.existsByTitre(PREMIERE_RECETTE)) {
            return;
        }
        ingredient("Pois chiches", "Épicerie");
        ingredient("Pain", "Boulangerie");
        ingredient("Ail", "Légume");
        ingredient("Cumin", "Épice");
        ingredient("Harissa", "Épice");
        ingredient("Huile d'olive", "Épicerie");
        ingredient("Citron", "Fruit");
        ingredient("Tomate", "Légume");
        ingredient("Poivron", "Légume");
        ingredient("Oignon", "Légume");
        ingredient("Œuf", "Produit frais");
        ingredient("Pomme de terre", "Légume");
        ingredient("Fromage", "Produit laitier");
        ingredient("Persil", "Herbe");
        ingredient("Carotte", "Légume");
        ingredient("Courgette", "Légume");
        ingredient("Lait", "Produit laitier");
        ingredient("Sucre", "Épicerie");
        ingredient("Fleur d'oranger", "Épicerie");
        ingredient("Pomme", "Fruit");
        ingredient("Banane", "Fruit");
        ingredient("Cannelle", "Épice");
        ingredient("Semoule", "Épicerie");
        ingredient("Farine", "Épicerie");

        recette("Lablabi au pain rassis", Difficulte.FACILE, 35, "lablabi",
                "Faire cuire les pois chiches trempés la veille avec l'ail et le cumin jusqu'à ce qu'ils soient tendres.\n"
                        + "Couper le pain rassis en morceaux et le répartir dans les bols.\n"
                        + "Verser les pois chiches et leur bouillon brûlant sur le pain.\n"
                        + "Ajouter la harissa, le jus de citron et l'huile d'olive. Servir aussitôt.",
                i("Pois chiches", 400, "g"),
                i("Pain", 200, "g"),
                i("Ail", 3, "gousses"),
                i("Cumin", 1, "c. à soupe"),
                i("Harissa", 1, "c. à café"),
                i("Huile d'olive", 3, "c. à soupe"),
                i("Citron", 1, "pièce"));

        recette("Chakchouka aux légumes fatigués", Difficulte.FACILE, 30, "chakchouka",
                "Faire revenir l'oignon et l'ail dans l'huile d'olive.\n"
                        + "Ajouter les poivrons en lanières, puis les tomates bien mûres coupées en dés.\n"
                        + "Laisser mijoter 15 minutes à feu doux.\n"
                        + "Creuser quatre puits, y casser les œufs et couvrir 5 minutes.",
                i("Tomate", 5, "pièces"),
                i("Poivron", 2, "pièces"),
                i("Oignon", 1, "pièce"),
                i("Ail", 2, "gousses"),
                i("Œuf", 4, "pièces"),
                i("Huile d'olive", 2, "c. à soupe"));

        recette("Slata mechouia", Difficulte.MOYEN, 45, "mechouia",
                "Griller les légumes entiers au four ou sur la flamme jusqu'à ce que la peau noircisse.\n"
                        + "Les enfermer 10 minutes dans une boîte, puis les peler et les épépiner.\n"
                        + "Hacher grossièrement au couteau.\n"
                        + "Assaisonner avec le citron et l'huile d'olive. Servir frais.",
                i("Tomate", 4, "pièces"),
                i("Poivron", 4, "pièces"),
                i("Oignon", 1, "pièce"),
                i("Ail", 3, "gousses"),
                i("Huile d'olive", 3, "c. à soupe"),
                i("Citron", 1, "pièce"));

        recette("Ojja aux pommes de terre", Difficulte.FACILE, 35, "ojja",
                "Couper les pommes de terre en petits dés et les faire dorer dans l'huile d'olive.\n"
                        + "Ajouter l'ail, la harissa et les tomates concassées avec un verre d'eau.\n"
                        + "Cuire 20 minutes à couvert.\n"
                        + "Ajouter les œufs et mélanger légèrement hors du feu.",
                i("Pomme de terre", 3, "pièces"),
                i("Tomate", 3, "pièces"),
                i("Œuf", 3, "pièces"),
                i("Ail", 3, "gousses"),
                i("Harissa", 1, "c. à café"),
                i("Huile d'olive", 3, "c. à soupe"));

        recette("Tajine tunisien aux restes", Difficulte.MOYEN, 50, "tajine",
                "Préchauffer le four à 180 degrés.\n"
                        + "Mélanger les œufs battus, le fromage, le persil ciselé et le pain rassis émietté.\n"
                        + "Ajouter les restes de légumes ou de viande déjà cuits.\n"
                        + "Verser dans un moule huilé et cuire 35 minutes. Découper en parts, chaud ou froid.",
                i("Œuf", 6, "pièces"),
                i("Fromage", 150, "g"),
                i("Persil", 1, "bouquet"),
                i("Pomme de terre", 2, "pièces"),
                i("Pain", 80, "g"),
                i("Oignon", 1, "pièce"));

        recette("Soupe de légumes du frigo", Difficulte.FACILE, 35, "soupe",
                "Laver et couper tous les légumes, même un peu flétris.\n"
                        + "Faire revenir l'oignon, ajouter les légumes et couvrir d'eau.\n"
                        + "Cuire 25 minutes.\n"
                        + "Mixer, puis ajouter un filet d'huile d'olive. Se congèle très bien.",
                i("Carotte", 3, "pièces"),
                i("Courgette", 2, "pièces"),
                i("Pomme de terre", 2, "pièces"),
                i("Oignon", 1, "pièce"),
                i("Huile d'olive", 1, "c. à soupe"));

        recette("Pain perdu à la fleur d'oranger", Difficulte.FACILE, 15, "painperdu",
                "Battre les œufs avec le lait, le sucre et la fleur d'oranger.\n"
                        + "Tremper les tranches de pain dur une minute de chaque côté.\n"
                        + "Les dorer à la poêle, 3 minutes par face.\n"
                        + "Servir tiède avec des fruits de saison.",
                i("Pain", 6, "tranches"),
                i("Lait", 250, "ml"),
                i("Œuf", 2, "pièces"),
                i("Sucre", 40, "g"),
                i("Fleur d'oranger", 1, "c. à soupe"));

        recette("Compote de fruits trop mûrs", Difficulte.FACILE, 25, "compote",
                "Éplucher les fruits et retirer les parties abîmées.\n"
                        + "Les couper en morceaux avec un fond d'eau, le citron et la cannelle.\n"
                        + "Cuire 20 minutes à feu doux en remuant.\n"
                        + "Écraser à la fourchette. Se garde 4 jours au réfrigérateur.",
                i("Pomme", 4, "pièces"),
                i("Banane", 1, "pièce"),
                i("Citron", 1, "pièce"),
                i("Cannelle", 1, "c. à café"));

        recette("Couscous aux légumes d'hiver", Difficulte.MOYEN, 75, "couscous",
                "Faire revenir les oignons avec la harissa et un peu de concentré de tomate.\n"
                        + "Ajouter les pois chiches trempés et l'eau, puis cuire 30 minutes.\n"
                        + "Ajouter les légumes en gros morceaux, du plus dur au plus tendre.\n"
                        + "Cuire la semoule à la vapeur en deux fois et servir avec le bouillon.",
                i("Semoule", 500, "g"),
                i("Pois chiches", 200, "g"),
                i("Carotte", 4, "pièces"),
                i("Courgette", 2, "pièces"),
                i("Pomme de terre", 3, "pièces"),
                i("Oignon", 2, "pièces"),
                i("Harissa", 1, "c. à soupe"));

        recette("Cake aux bananes noircies", Difficulte.FACILE, 60, "bananes",
                "Préchauffer le four à 175 degrés.\n"
                        + "Écraser les bananes très mûres, puis ajouter les œufs, le sucre et le lait.\n"
                        + "Incorporer la farine et un sachet de levure.\n"
                        + "Cuire 45 minutes dans un moule à cake. La lame d'un couteau doit ressortir sèche.",
                i("Banane", 3, "pièces"),
                i("Farine", 220, "g"),
                i("Œuf", 2, "pièces"),
                i("Sucre", 80, "g"),
                i("Lait", 50, "ml"));

        // Garde-manger de citoyen1 : de quoi montrer les recommandations et la liste de courses
        produit("Tomate", 2);
        produit("Œuf", 9);
        produit("Oignon", 20);
        produit("Pain", 1);
        produit("Banane", 2);
        produit("Lait", 4);
        favori("Chakchouka aux légumes fatigués", 5);
        favori("Pain perdu à la fleur d'oranger", 4);
    }

    /** Quantité d'un ingrédient dans une recette. */
    private record Ligne(String nom, double quantite, String unite) {
    }

    private static Ligne i(String nom, double quantite, String unite) {
        return new Ligne(nom, quantite, unite);
    }

    private Ingredient ingredient(String nom, String categorie) {
        return ingredients.findByNomIgnoreCase(nom).orElseGet(() -> ingredients.save(new Ingredient(nom, categorie)));
    }

    private void recette(String titre, Difficulte difficulte, int minutes, String photo, String instructions, Ligne... lignes) {
        Recette r = new Recette();
        r.setTitre(titre);
        r.setDifficulte(difficulte);
        r.setTempsPreparation(minutes);
        r.setUrlImage("/images/" + photo + ".jpg");
        r.setInstructions(instructions);
        for (Ligne ligne : lignes) {
            IngredientRecette ir = new IngredientRecette();
            ir.setIngredient(ingredients.findByNomIgnoreCase(ligne.nom()).orElseThrow());
            ir.setQuantite(BigDecimal.valueOf(ligne.quantite()));
            ir.setUnite(ligne.unite());
            r.addIngredient(ir);
        }
        recettes.save(r);
    }

    private void produit(String nom, int joursRestants) {
        ProduitGardeManger p = new ProduitGardeManger();
        p.setUtilisateurId("citoyen1");
        p.setNom(nom);
        p.setDatePeremption(LocalDate.now().plusDays(joursRestants));
        p.setIngredient(ingredients.findByNomIgnoreCase(nom).orElse(null));
        gardeManger.save(p);
    }

    private void favori(String titre, int note) {
        Favori f = new Favori();
        f.setUtilisateurId("citoyen1");
        f.setRecette(recettes.findByTitreContainingIgnoreCase(titre).get(0));
        f.setNote(note);
        favoris.save(f);
    }
}
