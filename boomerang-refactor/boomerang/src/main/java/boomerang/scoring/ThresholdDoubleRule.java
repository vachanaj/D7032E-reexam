package boomerang.scoring;

import boomerang.model.Card;
import boomerang.model.PlayerSheet;
import boomerang.model.SymbolCategory;

/** Sums symbol values; a total of 1..threshold is doubled, a larger total scores as is (Collections). */
public final class ThresholdDoubleRule implements ScoringRule {
    private final String name;
    private final SymbolCategory category;
    private final int threshold;

    public ThresholdDoubleRule(String name, SymbolCategory category, int threshold) {
        this.name = name;
        this.category = category;
        this.threshold = threshold;
    }

    @Override
    public String name() { return name; }

    @Override
    public int score(RoundContext ctx, PlayerSheet sheet) {
        int sum = 0;
        for (Card c : ctx.roundCards()) {
            sum += c.symbol(category).map(s -> s.value()).orElse(0);
        }
        return (sum >= 1 && sum <= threshold) ? sum * 2 : sum;
    }
}
