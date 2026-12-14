package tn.esprit.refood.recipes.client;

import java.util.Date;

/**
 * DTO de réponse minimal aligné sur OffreResponseDTO de MS01.
 */
public class OffreInfo {

    private Long id;
    private String titre;
    private String description;
    private Date dateExpiration;
    private Integer quantite;
    private String typeOffre;
    private String statutOffre;

    public OffreInfo() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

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

    public String getStatutOffre() { return statutOffre; }
    public void setStatutOffre(String statutOffre) { this.statutOffre = statutOffre; }
}
