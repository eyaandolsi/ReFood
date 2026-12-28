package tn.esprit.refood.donations.dto;

/** Bilan d'une association. Le CO2 est une estimation : voir ImpactService. */
public record ImpactResponse(Long associationId, String nom, long donsRecus, long donsEnCours,
                             long quantiteSauvee, double co2EviteKg, String methode) {
}
