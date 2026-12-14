package boomerang.scoring;

import java.util.HashMap;
import java.util.Map;

import boomerang.model.Card;
import boomerang.model.PlayerSheet;
import boomerang.model.Symbol;
import boomerang.model.SymbolCategory;

/**
 * Scores each matching pair of symbols once at the symbol's value. Three of a kind is one pair,
 * four of a kind is two (Animals, Transport).
 */
public final class PairRule implements ScoringRule {
    private final String name;
    private final SymbolCategory category;

    public PairRule(String name, SymbolCategory category) {
        this.name = name;
        this.category = category;
    }

    @Override
    public String name() { return name; }

    @Override
    public int score(RoundContext ctx, PlayerSheet sheet) {
        Map<String, Integer> counts = new HashMap<>();
        Map<String, Integer> values = new HashMap<>();
        for (Card c : ctx.roundCards()) {
            Symbol s = c.symbols().get(category);
            if (s != null) {
                counts.merge(s.name(), 1, Integer::sum);
                values.put(s.name(), s.value());
            }
        }
        int total = 0;
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            total += (e.getValue() / 2) * values.get(e.getKey());
        }
        return total;
    }
}
