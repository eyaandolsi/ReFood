package tn.esprit.refood.events.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.esprit.refood.events.domain.Evenement;
import tn.esprit.refood.events.domain.TypeEvenement;

import java.time.LocalDateTime;

/** Données acceptées à la création et à la modification d'un événement. */
public record EvenementRequest(
        @NotBlank(message = "Le titre est obligatoire") String titre,
        @NotNull(message = "Le type est obligatoire") TypeEvenement type,
        Long associationId,
        String description,
        String lieu,
        @NotNull(message = "La date de début est obligatoire") LocalDateTime dateDebut,
        @NotNull(message = "La date de fin est obligatoire") LocalDateTime dateFin,
        @Min(value = 1, message = "La capacité doit être supérieure à zéro") int capacite,
        String organisateurId,
        @Size(max = 500, message = "L'adresse de l'image est trop longue") String urlImage
) {
    public Evenement toEntity() {
        Evenement e = new Evenement();
        e.setTitre(titre);
        e.setType(type);
        e.setAssociationId(associationId);
        e.setDescription(description);
        e.setLieu(lieu);
        e.setDateDebut(dateDebut);
        e.setDateFin(dateFin);
        e.setCapacite(capacite);
        e.setOrganisateurId(organisateurId);
        e.setUrlImage(urlImage);
        return e;
    }
}
