package boomerang.rules;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import boomerang.model.Card;

/** Shuffles with a (seedable) {@link Random}. */
public final class RandomShuffler implements Shuffler {
    private final Random random;

    public RandomShuffler(Random random) {
        this.random = random;
    }

    @Override
    public List<Card> shuffle(List<Card> cards) {
        List<Card> copy = new ArrayList<>(cards);
        Collections.shuffle(copy, random);
        return copy;
    }
}
