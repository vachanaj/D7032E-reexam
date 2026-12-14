package boomerang.scoring;

import boomerang.model.PlayerSheet;

/** Australia: equal totals are broken by the most Throw & Catch points. */
public final class ThrowCatchTieBreaker implements TieBreaker {
    @Override
    public int compare(PlayerSheet a, PlayerSheet b) {
        return Integer.compare(
                a.categoryTotal(ThrowCatchAbsDiffRule.NAME),
                b.categoryTotal(ThrowCatchAbsDiffRule.NAME));
    }
}
