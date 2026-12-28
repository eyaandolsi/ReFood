package tn.esprit.refood.donations.dto;

import tn.esprit.refood.donations.entity.Association;

/** Fiche publique d'une association vérifiée. */
public record AnnuaireResponse(Long id, String nom, String adresse, boolean verifiee, String urlImage) {
    public static AnnuaireResponse from(Association a) {
        return new AnnuaireResponse(a.getId(), a.getNom(), a.getAdresse(), a.isVerifiee(), a.getUrlImage());
    }
}
