package boomerang.scoring;

import boomerang.model.PlayerSheet;

/** A mandatory per-round scoring category. Implementations must not mutate the sheet. */
public interface ScoringRule {
    /** Category name used in score breakdowns, e.g. "Collections". */
    String name();

    int score(RoundContext ctx, PlayerSheet sheet);
}
