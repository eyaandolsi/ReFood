package tn.esprit.refood.intelligence.service;

import tn.esprit.refood.intelligence.entity.HistoryRecord;

import java.util.List;
import java.util.Map;

/**
 * Service pour la collecte et la gestion de l'historique des événements.
 */
public interface HistoryService {

    /**
     * Enregistrer un événement dans l'historique.
     */
    HistoryRecord recordEvent(String source, String eventType, Map<String, Object> payload);

    /**
     * Récupérer tous les enregistrements.
     */
    List<HistoryRecord> getAllRecords();

    /**
     * Récupérer les enregistrements par source.
     */
    List<HistoryRecord> getBySource(String source);

    /**
     * Récupérer les enregistrements par type d'événement.
     */
    List<HistoryRecord> getByEventType(String eventType);

    /**
     * Supprimer les enregistrements avant une date (nettoyage).
     */
    void deleteOldRecords();
}
