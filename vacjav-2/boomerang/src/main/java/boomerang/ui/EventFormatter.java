package boomerang.ui;

import java.util.stream.Collectors;

import boomerang.event.GameEvent;

/** Single place that turns events into text, shared by the console listener and the network layer. */
public final class EventFormatter {
    private EventFormatter() { }

    public static String format(GameEvent event) {
        return switch (event) {
            case GameEvent.RoundStarted e -> "=== Round " + e.round() + " ===";
            case GameEvent.CardDrafted e ->
                    e.player() + " drafted " + e.card().siteName() + " [" + e.card().siteId() + "]";
            case GameEvent.CatchAssigned e -> e.player() + ": Throw " + e.throwCard().throwNumber()
                    + " (" + e.throwCard().siteName() + ") / Catch " + e.catchCard().throwNumber()
                    + " (" + e.catchCard().siteName() + ")";
            case GameEvent.RoundScored e -> "--- Round " + e.round() + " scores ---\n"
                    + e.breakdown().entrySet().stream()
                            .map(en -> en.getKey() + ": " + en.getValue()
                                    + " = " + en.getValue().values().stream().mapToInt(Integer::intValue).sum())
                            .collect(Collectors.joining("\n"));
            case GameEvent.GameEnded e -> "=== Game over ===\nTotals: " + e.standings().totals()
                    + "\nWinner(s): " + e.standings().winners();
        };
    }
}
