package tn.esprit.refood.recipes.client;

import java.util.Date;

/**
 * DTO de requête aligné sur OffreRequestDTO de MS01.
 */
public class OffreRequest {

    private String titre;
    private String description;
    private Date dateExpiration;
    private Integer quantite;
    private String typeOffre;   // OFFRE_PAYANTE ou OFFRE_GRATUITE
    private Long categorieId;

    public OffreRequest() {
    }

    public OffreRequest(String titre, String description, Date dateExpiration,
                        Integer quantite, String typeOffre, Long categorieId) {
        this.titre = titre;
        this.description = description;
        this.dateExpiration = dateExpiration;
        this.quantite = quantite;
        this.typeOffre = typeOffre;
        this.categorieId = categorieId;
    }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Date getDateExpiration() { return dateExpiration; }
    public void setDateExpiration(Date dateExpiration) { this.dateExpiration = dateExpiration; }

    public Integer getQuantite() { return quantite; }
    public void setQuantite(Integer quantite) { this.quantite = quantite; }

    public String getTypeOffre() { return typeOffre; }
    public void setTypeOffre(String typeOffre) { this.typeOffre = typeOffre; }

    public Long getCategorieId() { return categorieId; }
    public void setCategorieId(Long categorieId) { this.categorieId = categorieId; }
}
