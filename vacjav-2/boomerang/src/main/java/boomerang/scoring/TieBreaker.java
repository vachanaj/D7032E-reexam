package boomerang.scoring;

import boomerang.model.PlayerSheet;

/** Orders two players with equal totals. Positive means {@code a} ranks above {@code b}. */
public interface TieBreaker {
    int compare(PlayerSheet a, PlayerSheet b);
}
