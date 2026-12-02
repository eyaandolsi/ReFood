package tn.esprit.refood.intelligence.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.refood.intelligence.entity.HistoryRecord;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository pour les enregistrements d'historique d'événements.
 */
@Repository
public interface HistoryRecordRepository extends MongoRepository<HistoryRecord, String> {

    /**
     * Récupérer les enregistrements par source (MS01, MS02, MS03, MS04)
     */
    List<HistoryRecord> findBySource(String source);

    /**
     * Récupérer les enregistrements par type d'événement
     */
    List<HistoryRecord> findByEventType(String eventType);

    /**
     * Récupérer les enregistrements après une date donnée
     */
    List<HistoryRecord> findByReceivedAtAfter(LocalDateTime after);

    /**
     * Récupérer les enregistrements par source et type d'événement
     */
    List<HistoryRecord> findBySourceAndEventType(String source, String eventType);
}
