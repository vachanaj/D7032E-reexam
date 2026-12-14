package boomerang;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import boomerang.model.Card;
import boomerang.model.PlayerId;
import boomerang.model.Symbol;
import boomerang.model.SymbolCategory;
import boomerang.scoring.RoundContext;

/** Small builders so tests can create exactly the cards a scenario needs. */
final class TestCards {
    private TestCards() { }

    static Card card(String id, String region, int number, Symbol green, Symbol yellow, Symbol blue) {
        Map<SymbolCategory, Symbol> m = new EnumMap<>(SymbolCategory.class);
        if (green != null) m.put(SymbolCategory.GREEN, green);
        if (yellow != null) m.put(SymbolCategory.YELLOW, yellow);
        if (blue != null) m.put(SymbolCategory.BLUE, blue);
        return new Card(id, "Site " + id, region, number, m);
    }

    static Card numbered(String id, int number) {
        return card(id, "R", number, null, null, null);
    }

    static Card green(String id, String name, int value) {
        return card(id, "R", 1, new Symbol(name, value), null, null);
    }

    static Card animal(String id, String name, int value) {
        return card(id, "R", 1, null, new Symbol(name, value), null);
    }

    static Card activity(String id, String name) {
        return card(id, "R", 1, null, null, new Symbol(name, 0));
    }

    /** Seven-card context: first card = Throw, last = Catch, the middle five are drafted. */
    static RoundContext context(List<Card> sevenCards) {
        if (sevenCards.size() != 7) throw new IllegalArgumentException("need 7 cards");
        return new RoundContext(new PlayerId("P1"), 1, sevenCards.get(0),
                sevenCards.subList(1, 6), sevenCards.get(6), Map.of());
    }

    /** Pads with number-only filler cards (ids f0, f1, ...) up to seven cards. */
    static RoundContext padded(Card... cards) {
        java.util.ArrayList<Card> all = new java.util.ArrayList<>(List.of(cards));
        int i = 0;
        while (all.size() < 7) all.add(numbered("f" + i++, 1));
        return context(all);
    }
}
