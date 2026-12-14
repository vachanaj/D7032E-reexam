package boomerang.rules;

import java.util.List;

import boomerang.model.Card;

/** Injectable shuffling so tests can use a deterministic order. */
@FunctionalInterface
public interface Shuffler {
    List<Card> shuffle(List<Card> cards);
}
