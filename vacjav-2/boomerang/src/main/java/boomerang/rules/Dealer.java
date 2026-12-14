package boomerang.rules;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import boomerang.exception.GameRuleException;
import boomerang.model.Card;
import boomerang.model.PlayerId;

/**
 * Shuffles and deals seven cards per player. With fewer than four players some cards are left over;
 * if {@code leftoversFirst} is set (the printed rulebook) those cards are guaranteed to be dealt next
 * round, otherwise the whole deck is reshuffled.
 */
public final class Dealer {
    public static final int HAND_SIZE = 7;

    public record Deal(Map<PlayerId, List<Card>> hands, List<Card> leftovers) { }

    private final Shuffler shuffler;
    private final boolean leftoversFirst;

    public Dealer(Shuffler shuffler, boolean leftoversFirst) {
        this.shuffler = shuffler;
        this.leftoversFirst = leftoversFirst;
    }

    public Deal deal(List<Card> fullDeck, List<PlayerId> players, List<Card> previousLeftovers) {
        if (fullDeck.size() < players.size() * HAND_SIZE) {
            throw new GameRuleException("Deck too small for " + players.size() + " players");
        }
        List<Card> deck = new ArrayList<>();
        if (leftoversFirst && !previousLeftovers.isEmpty()) {
            deck.addAll(previousLeftovers);
            List<Card> rest = new ArrayList<>(fullDeck);
            rest.removeAll(previousLeftovers);
            deck.addAll(shuffler.shuffle(rest));
        } else {
            deck.addAll(shuffler.shuffle(fullDeck));
        }

        Map<PlayerId, List<Card>> hands = new LinkedHashMap<>();
        int index = 0;
        for (PlayerId p : players) {
            hands.put(p, new ArrayList<>(deck.subList(index, index + HAND_SIZE)));
            index += HAND_SIZE;
        }
        return new Deal(hands, List.copyOf(deck.subList(index, deck.size())));
    }
}
