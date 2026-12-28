package tn.esprit.refood.offers.dto;

import java.util.Date;

/**
 * DTO pour la réponse d'une offre.
 * Expose uniquement les données nécessaires au client.
 */
public class OffreResponseDTO {

    private Long id;
    private String titre;
    private String description;
    private Date dateExpiration;
    private Integer quantite;
    private String typeOffre;
    private String statutOffre;
    private CategorieResponseDTO categorie;

    private String commercantId;
    private String urlImage;
    private Double prix;   // prix unitaire en dinars (offres payantes)
    private Long joursRestants;    // null si l'offre n'a pas de date d'expiration
    private boolean aSauverVite;   // disponible et expire dans moins de 48 h

    public Double getPrix() { return prix; }
    public void setPrix(Double prix) { this.prix = prix; }
    public String getUrlImage() { return urlImage; }
    public void setUrlImage(String urlImage) { this.urlImage = urlImage; }
    public Long getJoursRestants() { return joursRestants; }
    public void setJoursRestants(Long joursRestants) { this.joursRestants = joursRestants; }
    public boolean isASauverVite() { return aSauverVite; }
    public void setASauverVite(boolean aSauverVite) { this.aSauverVite = aSauverVite; }

    public String getCommercantId() { return commercantId; }
    public void setCommercantId(String commercantId) { this.commercantId = commercantId; }

    public OffreResponseDTO() {
    }

    public OffreResponseDTO(Long id, String titre, String description, Date dateExpiration, Integer quantite, String typeOffre, String statutOffre, CategorieResponseDTO categorie) {
        this.id = id;
        this.titre = titre;
        this.description = description;
        this.dateExpiration = dateExpiration;
        this.quantite = quantite;
        this.typeOffre = typeOffre;
        this.statutOffre = statutOffre;
        this.categorie = categorie;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Date getDateExpiration() {
        return dateExpiration;
    }

    public void setDateExpiration(Date dateExpiration) {
        this.dateExpiration = dateExpiration;
    }

    public Integer getQuantite() {
        return quantite;
    }

    public void setQuantite(Integer quantite) {
        this.quantite = quantite;
    }

    public String getTypeOffre() {
        return typeOffre;
    }

    public void setTypeOffre(String typeOffre) {
        this.typeOffre = typeOffre;
    }

    public String getStatutOffre() {
        return statutOffre;
    }

    public void setStatutOffre(String statutOffre) {
        this.statutOffre = statutOffre;
    }

    public CategorieResponseDTO getCategorie() {
        return categorie;
    }

    public void setCategorie(CategorieResponseDTO categorie) {
        this.categorie = categorie;
    }
}
