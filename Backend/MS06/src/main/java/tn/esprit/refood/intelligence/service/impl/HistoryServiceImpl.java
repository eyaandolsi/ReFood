package tn.esprit.refood.intelligence.service.impl;

import org.springframework.stereotype.Service;
import tn.esprit.refood.intelligence.entity.HistoryRecord;
import tn.esprit.refood.intelligence.repository.HistoryRecordRepository;
import tn.esprit.refood.intelligence.service.HistoryService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Implémentation du service d'historique.
 */
@Service
public class HistoryServiceImpl implements HistoryService {

    private final HistoryRecordRepository repository;

    public HistoryServiceImpl(HistoryRecordRepository repository) {
        this.repository = repository;
    }

    @Override
    public HistoryRecord recordEvent(String source, String eventType, Map<String, Object> payload) {
        HistoryRecord record = new HistoryRecord(source, eventType, payload);
        return repository.save(record);
    }

    @Override
    public List<HistoryRecord> getAllRecords() {
        return repository.findAll();
    }

    @Override
    public List<HistoryRecord> getBySource(String source) {
        return repository.findBySource(source);
    }

    @Override
    public List<HistoryRecord> getByEventType(String eventType) {
        return repository.findByEventType(eventType);
    }

    @Override
    public void deleteOldRecords() {
        // Supprimer les enregistrements de plus de 90 jours
        LocalDateTime cutoff = LocalDateTime.now().minusDays(90);
        List<HistoryRecord> oldRecords = repository.findByReceivedAtAfter(cutoff);
        if (!oldRecords.isEmpty()) {
            repository.deleteAll(oldRecords);
        }
    }
}
