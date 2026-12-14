package boomerang.ui;

import java.util.List;
import java.util.stream.Collectors;

import boomerang.model.Card;
import boomerang.model.SymbolCategory;

/** Renders cards as text. Uses icon colours (green/yellow/blue) because they are edition-neutral. */
public final class CardFormatter {
    private CardFormatter() { }

    public static String format(Card c) {
        return String.format("[%s] %-26s %-18s #%d | green: %-12s yellow: %-11s blue: %s",
                c.siteId(), c.siteName(), c.region(), c.throwNumber(),
                symbol(c, SymbolCategory.GREEN), symbol(c, SymbolCategory.YELLOW), symbol(c, SymbolCategory.BLUE));
    }

    public static String formatList(List<Card> cards) {
        return cards.isEmpty() ? "  (none)"
                : cards.stream().map(c -> "  " + format(c)).collect(Collectors.joining("\n"));
    }

    private static String symbol(Card c, SymbolCategory cat) {
        return c.symbol(cat).map(s -> s.name()).orElse("-");
    }
}
