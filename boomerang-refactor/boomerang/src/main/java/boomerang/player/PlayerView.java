package boomerang.player;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import boomerang.model.Card;
import boomerang.model.PlayerId;

/**
 * What one player is allowed to see. Opponents' Throw cards are never included, which enforces
 * requirement 5 by construction rather than by convention.
 */
public record PlayerView(
        PlayerId self,
        int roundNumber,
        List<Card> hand,
        Optional<Card> throwCard,
        List<Card> drafted,
        Map<PlayerId, List<Card>> opponentsDrafted) {

    public PlayerView {
        hand = List.copyOf(hand);
        drafted = List.copyOf(drafted);
        opponentsDrafted = Map.copyOf(opponentsDrafted);
    }
}
