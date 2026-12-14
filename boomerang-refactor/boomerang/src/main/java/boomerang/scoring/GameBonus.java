package boomerang.scoring;

import java.util.Map;

import boomerang.model.PlayerId;
import boomerang.model.PlayerSheet;

/**
 * A bonus that depends on all players (e.g. first to complete a region). Evaluated once per round,
 * after every player's sites have been recorded, so simultaneous completion shares the bonus.
 */
public interface GameBonus {
    String name();

    /** Returns points per player (only non-zero entries) and records any state on the sheets. */
    Map<PlayerId, Integer> award(Map<PlayerId, PlayerSheet> sheets);
}
