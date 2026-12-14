package boomerang.scoring;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import boomerang.model.PlayerId;
import boomerang.model.PlayerSheet;

/** Applies an edition's rules and bonuses to a finished round and updates the sheets. */
public final class RoundScorer {
    private final List<ScoringRule> rules;
    private final List<GameBonus> bonuses;

    public RoundScorer(List<ScoringRule> rules, List<GameBonus> bonuses) {
        this.rules = List.copyOf(rules);
        this.bonuses = List.copyOf(bonuses);
    }

    /**
     * @param choicePoints points already decided in the choice phase, per player and category
     * @return the per-category points each player earned this round
     */
    public Map<PlayerId, Map<String, Integer>> score(
            Map<PlayerId, RoundContext> contexts,
            Map<PlayerId, PlayerSheet> sheets,
            Map<PlayerId, Map<String, Integer>> choicePoints) {

        Map<PlayerId, Map<String, Integer>> breakdown = new LinkedHashMap<>();
        for (Map.Entry<PlayerId, RoundContext> e : contexts.entrySet()) {
            PlayerSheet sheet = sheets.get(e.getKey());
            Map<String, Integer> points = new LinkedHashMap<>();
            for (ScoringRule rule : rules) {
                points.put(rule.name(), rule.score(e.getValue(), sheet));
            }
            points.putAll(choicePoints.getOrDefault(e.getKey(), Map.of()));
            breakdown.put(e.getKey(), points);
        }

        // Sites are recorded only after every rule ran, so rules see the state from before this round.
        for (Map.Entry<PlayerId, RoundContext> e : contexts.entrySet()) {
            PlayerSheet sheet = sheets.get(e.getKey());
            e.getValue().roundCards().forEach(c -> sheet.markVisited(c.siteId()));
        }

        for (GameBonus bonus : bonuses) {
            for (Map.Entry<PlayerId, Integer> award : bonus.award(sheets).entrySet()) {
                breakdown.get(award.getKey()).merge(bonus.name(), award.getValue(), Integer::sum);
            }
        }

        for (Map.Entry<PlayerId, Map<String, Integer>> e : breakdown.entrySet()) {
            PlayerSheet sheet = sheets.get(e.getKey());
            e.getValue().forEach(sheet::addPoints);
        }
        return breakdown;
    }
}
