package tn.esprit.refood.offers.repository;

import tn.esprit.refood.offers.entity.StatutOffre;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;
import tn.esprit.refood.offers.entity.Offre;

@Repository
public interface OffreRepository extends JpaRepository<Offre, Long> {

    boolean existsByTitre(String titre);

    /** Offres encore disponibles dont la date d'expiration tombe avant la limite, la plus urgente en premier. */
    List<Offre> findByStatutOffreAndDateExpirationBeforeOrderByDateExpirationAsc(StatutOffre statut, Date limite);

    /** Lit l'offre en la verrouillant : deux commandes en même temps ne peuvent pas vendre deux fois le même stock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Offre> findAvecVerrouById(Long id);

}
