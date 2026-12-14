package boomerang.player;

import java.util.List;
import java.util.Map;

import boomerang.model.Card;

/** Asks a player to pick one option of an optional scoring category, or none. */
public record ChoiceRequest(String ruleName, Map<String, Integer> optionsWithPoints, List<Card> roundCards) {
    public ChoiceRequest {
        optionsWithPoints = Map.copyOf(optionsWithPoints);
        roundCards = List.copyOf(roundCards);
    }
}
