package boomerang.ui;

import java.io.PrintStream;

import boomerang.event.GameEvent;
import boomerang.event.GameListener;

/** Prints game events as plain text. */
public final class ConsoleListener implements GameListener {
    private final PrintStream out;

    public ConsoleListener(PrintStream out) {
        this.out = out;
    }

    @Override
    public void onEvent(GameEvent event) {
        out.println(EventFormatter.format(event));
    }
}
