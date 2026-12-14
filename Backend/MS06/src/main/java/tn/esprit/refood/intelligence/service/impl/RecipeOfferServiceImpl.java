package tn.esprit.refood.intelligence.service.impl;

import org.springframework.stereotype.Service;
import tn.esprit.refood.intelligence.dto.RecipeOfferDTO;
import tn.esprit.refood.intelligence.entity.HistoryRecord;
import tn.esprit.refood.intelligence.repository.HistoryRecordRepository;
import tn.esprit.refood.intelligence.service.RecipeOfferService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Implémentation : jointure entre les événements recipe.sold (MS05)
 * et offer.published (MS01) dans la collection history_records.
 *
 * Score heuristique (MVP, cohérent avec le reste de MS06) :
 *   score = quantite * (OFFRE_PAYANTE ? 1.5 : 1.0)
 * Les offres payantes sont favorisées car monétisables.
 */
@Service
public class RecipeOfferServiceImpl implements RecipeOfferService {

    private final HistoryRecordRepository historyRepository;

    public RecipeOfferServiceImpl(HistoryRecordRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    @Override
    public List<RecipeOfferDTO> getRecipeOffers(String typeOffre, int limit) {
        // Index des offres publiées par offreId
        Map<Long, HistoryRecord> offersById = new HashMap<>();
        for (HistoryRecord r : historyRepository.findByEventType("offer.published")) {
            Long offreId = asLong(r.getPayload() != null ? r.getPayload().get("offreId") : null);
            if (offreId != null) {
                offersById.put(offreId, r);
            }
        }

        List<RecipeOfferDTO> result = new ArrayList<>();
        for (HistoryRecord sold : historyRepository.findByEventType("recipe.sold")) {
            Map<String, Object> p = sold.getPayload();
            if (p == null) continue;

            Long offreId = asLong(p.get("offreId"));
            HistoryRecord offer = offreId != null ? offersById.get(offreId) : null;
            Map<String, Object> op = offer != null ? offer.getPayload() : Map.of();

            String type = asString(p.get("typeOffre"), asString(op.get("typeOffre"), null));
            if (typeOffre != null && !typeOffre.isBlank()
                    && (type == null || !typeOffre.equalsIgnoreCase(type))) {
                continue;
            }

            Integer quantite = asInteger(p.get("quantite"), asInteger(op.get("quantite"), 0));
            double score = quantite * ("OFFRE_PAYANTE".equalsIgnoreCase(type) ? 1.5 : 1.0);

            result.add(new RecipeOfferDTO(
                    asLong(p.get("recetteId")),
                    offreId,
                    asString(p.get("titre"), asString(op.get("titre"), null)),
                    type,
                    quantite,
                    asString(op.get("categorie"), null),
                    asString(op.get("statutOffre"), null),
                    Math.round(score * 100.0) / 100.0,
                    asString(p.get("dateVente"), null)));
        }

        result.sort(Comparator.comparingDouble(RecipeOfferDTO::score).reversed());
        return limit > 0 && result.size() > limit ? result.subList(0, limit) : result;
    }

    private static Long asLong(Object o) {
        if (o instanceof Number n) return n.longValue();
        if (o instanceof String s && !s.isBlank()) {
            try { return Long.parseLong(s); } catch (NumberFormatException ignored) { }
        }
        return null;
    }

    private static Integer asInteger(Object o, Integer def) {
        Long v = asLong(o);
        return v != null ? v.intValue() : def;
    }

    private static String asString(Object o, String def) {
        return o != null ? String.valueOf(o) : def;
    }
}
