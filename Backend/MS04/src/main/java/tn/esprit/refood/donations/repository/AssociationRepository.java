package tn.esprit.refood.donations.repository;

import tn.esprit.refood.donations.entity.Association;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AssociationRepository extends JpaRepository<Association, Long> {

    boolean existsByNom(String nom);

    List<Association> findByVerifieeTrueOrderByNom();

}
