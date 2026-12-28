package tn.esprit.refood.articles.repository;

import tn.esprit.refood.articles.entity.Categorie;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CategorieRepository extends JpaRepository<Categorie, Long> {

    Optional<Categorie> findByNom(String nom);

    boolean existsByNomIgnoreCase(String nom);
}
