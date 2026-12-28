package tn.esprit.refood.intelligence.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import tn.esprit.refood.intelligence.entity.HistoryRecord;
import tn.esprit.refood.intelligence.repository.HistoryRecordRepository;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Historique de démonstration, ajouté une seule fois : 8 semaines d'offres simulées pour commercant1.
 * Chaque enregistrement porte « demo: true », pour ne pas être confondu avec un vrai événement RabbitMQ.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    /** Quantités par semaine, de la plus ancienne à la plus récente. */
    private static final Map<String, int[]> HISTORIQUE = Map.of(
            "Boulangerie", new int[]{18, 22, 25, 27, 33, 36, 41, 44},          // en hausse : déclenche une alerte
            "Fruits et légumes", new int[]{42, 38, 45, 40, 43, 39, 44, 41},    // stable
            "Produits laitiers", new int[]{34, 31, 27, 26, 22, 19, 17, 15},    // en baisse
            "Plats préparés", new int[]{8, 10, 9, 12, 13, 15, 16, 19});        // en hausse

    private final HistoryRecordRepository repository;

    public DataInitializer(HistoryRecordRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.demoChargee()) {
            return;
        }
        List<HistoryRecord> records = new ArrayList<>();
        HISTORIQUE.forEach((categorie, quantites) -> {
            for (int i = 0; i < quantites.length; i++) {
                LocalDateTime date = LocalDateTime.now().minusWeeks(quantites.length - i);
                Map<String, Object> payload = new HashMap<>();
                payload.put("demo", true);
                payload.put("titre", "Offre simulée : " + categorie);
                payload.put("categorieNom", categorie);
                payload.put("commercantId", "commercant1");
                payload.put("quantite", quantites[i]);
                payload.put("datePublication", date.toString());
                HistoryRecord record = new HistoryRecord("MS01-OFFERS", "offer.published", payload);
                record.setReceivedAt(date);
                records.add(record);
            }
        });
        repository.saveAll(records);
    }
}
