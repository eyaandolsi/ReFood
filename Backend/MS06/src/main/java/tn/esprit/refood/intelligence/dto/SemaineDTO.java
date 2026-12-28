package tn.esprit.refood.intelligence.dto;

import java.time.LocalDate;

/** Quantité proposée par un commerçant pendant une semaine (date du lundi), pour une catégorie. */
public record SemaineDTO(LocalDate semaine, String categorie, int quantite) {
}
