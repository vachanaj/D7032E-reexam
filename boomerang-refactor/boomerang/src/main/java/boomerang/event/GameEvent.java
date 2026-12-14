package boomerang.event;

import java.util.Map;

import boomerang.model.Card;
import boomerang.model.PlayerId;

/** Public facts about the game, published to listeners. Throw cards are only revealed at the Catch. */
public sealed interface GameEvent {
    record RoundStarted(int round) implements GameEvent { }

    record CardDrafted(PlayerId player, Card card) implements GameEvent { }

    /** Published once drafting ends; this is the first time the Throw card becomes public. */
    record CatchAssigned(PlayerId player, Card catchCard, Card throwCard) implements GameEvent { }

    record RoundScored(int round, Map<PlayerId, Map<String, Integer>> breakdown) implements GameEvent { }

    record GameEnded(Standings standings) implements GameEvent { }
}
