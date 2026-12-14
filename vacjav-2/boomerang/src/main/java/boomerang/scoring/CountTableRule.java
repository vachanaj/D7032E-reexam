package boomerang.scoring;

import java.util.LinkedHashMap;
import java.util.Map;

import boomerang.model.Card;
import boomerang.model.PlayerSheet;
import boomerang.model.Symbol;
import boomerang.model.SymbolCategory;

/**
 * Optional category: choose one symbol type, score a table value by how many you hold (Activities).
 * A type already scored in an earlier round is no longer offered.
 */
public final class CountTableRule implements ChoiceScoringRule {
    private final String name;
    private final SymbolCategory category;
    private final int[] pointsByCount;

    /** @param pointsByCount index = number of matching symbols; larger counts use the last entry */
    public CountTableRule(String name, SymbolCategory category, int[] pointsByCount) {
        this.name = name;
        this.category = category;
        this.pointsByCount = pointsByCount.clone();
    }

    @Override
    public String name() { return name; }

    @Override
    public Map<String, Integer> options(RoundContext ctx, PlayerSheet sheet) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Card c : ctx.roundCards()) {
            Symbol s = c.symbols().get(category);
            if (s != null && !sheet.hasUsedChoice(name, s.name())) {
                counts.merge(s.name(), 1, Integer::sum);
            }
        }
        Map<String, Integer> options = new LinkedHashMap<>();
        counts.forEach((symbol, n) -> options.put(symbol, pointsByCount[Math.min(n, pointsByCount.length - 1)]));
        return options;
    }
}
