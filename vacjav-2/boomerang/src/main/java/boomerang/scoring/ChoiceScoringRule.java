package boomerang.scoring;

import java.util.Map;

import boomerang.model.PlayerSheet;

/**
 * An optional category where the player picks one option per round (Activities, National Treasures).
 * The engine asks the player's controller, validates against {@link #options}, then awards the points.
 */
public interface ChoiceScoringRule {
    String name();

    /** Selectable options mapped to the points each would give. Already-used options are excluded. */
    Map<String, Integer> options(RoundContext ctx, PlayerSheet sheet);
}
