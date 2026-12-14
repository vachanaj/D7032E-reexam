package boomerang.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import boomerang.event.Standings;
import boomerang.model.PlayerId;
import boomerang.model.PlayerSheet;
import boomerang.scoring.TieBreaker;

/** Decides the winner: highest total, then the edition's tie-breaker. Kept separate so it can be tested alone. */
public final class Ranking {
    private Ranking() { }

    public static Standings rank(List<PlayerId> players, Map<PlayerId, PlayerSheet> sheets, TieBreaker tieBreaker) {
        Comparator<PlayerId> order = Comparator
                .comparingInt((PlayerId p) -> sheets.get(p).totalScore())
                .thenComparing((a, b) -> tieBreaker.compare(sheets.get(a), sheets.get(b)));
        PlayerId best = players.stream().max(order).orElseThrow();
        List<PlayerId> winners = new ArrayList<>();
        for (PlayerId p : players) {
            if (order.compare(p, best) == 0) {
                winners.add(p);
            }
        }
        Map<PlayerId, Integer> totals = new LinkedHashMap<>();
        players.forEach(p -> totals.put(p, sheets.get(p).totalScore()));
        return new Standings(totals, winners);
    }
}
