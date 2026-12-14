package boomerang.scoring;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import boomerang.model.Card;
import boomerang.model.PlayerId;

/**
 * Everything a scoring rule may look at for one player in one round. Other players' cards are
 * included so editions like Europe (National Treasures) can score against opponents.
 */
public record RoundContext(
        PlayerId player,
        int roundNumber,
        Card throwCard,
        List<Card> drafted,
        Card catchCard,
        Map<PlayerId, List<Card>> otherPlayersCards) {

    public RoundContext {
        drafted = List.copyOf(drafted);
        otherPlayersCards = Map.copyOf(otherPlayersCards);
    }

    /** The player's seven cards: Throw, the drafted cards and Catch. */
    public List<Card> roundCards() {
        List<Card> all = new ArrayList<>(drafted.size() + 2);
        all.add(throwCard);
        all.addAll(drafted);
        all.add(catchCard);
        return List.copyOf(all);
    }

    public int playerCount() {
        return otherPlayersCards.size() + 1;
    }
}
