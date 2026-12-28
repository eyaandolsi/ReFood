package tn.esprit.refood.recipes.dto;

import java.math.BigDecimal;
import java.util.List;

/** Ce qu'il faut acheter pour une recette, compte tenu du garde-manger de l'utilisateur. */
public record ListeCourses(Long recetteId, String titre, int pourcentageDisponible,
                           List<Article> aAcheter, List<Article> dejaDisponibles) {

    /** aFinir : le produit est dans le garde-manger et périme bientôt. */
    public record Article(String nom, BigDecimal quantite, String unite, boolean aFinir) {
    }
}
