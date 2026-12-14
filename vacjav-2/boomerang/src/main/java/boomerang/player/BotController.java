package boomerang.player;

import java.util.Comparator;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

import boomerang.model.Card;

/** A simple bot. All randomness comes from the injected {@link Random}, so games are reproducible. */
public final class BotController implements PlayerController {
    private final Random random;

    public BotController(Random random) {
        this.random = Objects.requireNonNull(random, "random");
    }

    /** Extreme numbers (far from 4) give the highest expected Throw and Catch difference. */
    @Override
    public String chooseThrow(PlayerView view) {
        return view.hand().stream()
                .max(Comparator.comparingInt((Card c) -> Math.abs(c.throwNumber() - 4)))
                .orElseThrow()
                .siteId();
    }

    @Override
    public String chooseDraft(PlayerView view) {
        return view.hand().get(random.nextInt(view.hand().size())).siteId();
    }

    @Override
    public Optional<String> chooseOption(ChoiceRequest request) {
        return request.optionsWithPoints().entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey);
    }
}
