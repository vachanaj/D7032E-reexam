package boomerang.event;

import java.util.List;
import java.util.Map;

import boomerang.model.PlayerId;

/** Final totals and the winner(s). More than one winner only if even the tie-breaker is level. */
public record Standings(Map<PlayerId, Integer> totals, List<PlayerId> winners) {
    public Standings {
        totals = Map.copyOf(totals);
        winners = List.copyOf(winners);
    }
}
