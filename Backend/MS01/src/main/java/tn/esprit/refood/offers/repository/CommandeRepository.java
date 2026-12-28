package tn.esprit.refood.offers.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.refood.offers.entity.Commande;

import java.util.List;

@Repository
public interface CommandeRepository extends JpaRepository<Commande, Long> {

    /** Commandes passées par l'utilisateur, ou reçues sur ses offres s'il est commerçant. */
    List<Commande> findByClientIdOrOffre_CommercantIdOrderByDateCommandeDesc(String clientId, String commercantId);
}
