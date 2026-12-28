package tn.esprit.refood.offers.repository;

import tn.esprit.refood.offers.entity.StatutOffre;

import java.util.Date;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.refood.offers.entity.Offre;

@Repository
public interface OffreRepository extends JpaRepository<Offre, Long> {

    boolean existsByTitre(String titre);

    /** Offres encore disponibles dont la date d'expiration tombe avant la limite, la plus urgente en premier. */
    List<Offre> findByStatutOffreAndDateExpirationBeforeOrderByDateExpirationAsc(StatutOffre statut, Date limite);

}
