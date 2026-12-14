package boomerang.scoring;

import boomerang.model.PlayerSheet;

/** Throw and Catch: the absolute difference between the two card numbers (Australia, Europe). */
public final class ThrowCatchAbsDiffRule implements ScoringRule {
    public static final String NAME = "Throw & Catch";

    @Override
    public String name() { return NAME; }

    @Override
    public int score(RoundContext ctx, PlayerSheet sheet) {
        return Math.abs(ctx.throwCard().throwNumber() - ctx.catchCard().throwNumber());
    }
}
