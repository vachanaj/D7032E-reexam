package boomerang.ui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.util.Map;
import java.util.Optional;

import boomerang.model.Card;
import boomerang.player.ChoiceRequest;
import boomerang.player.PlayerController;
import boomerang.player.PlayerView;

/** A human at a terminal. Re-asks until the input is valid, so the engine never sees a bad choice. */
public final class ConsoleController implements PlayerController {
    private final BufferedReader in;
    private final PrintStream out;

    public ConsoleController(BufferedReader in, PrintStream out) {
        this.in = in;
        this.out = out;
    }

    @Override
    public String chooseThrow(PlayerView v) {
        out.println("\nRound " + v.roundNumber() + " - choose your THROW card (kept hidden until the round ends).");
        return pickCard(v);
    }

    @Override
    public String chooseDraft(PlayerView v) {
        v.throwCard().ifPresent(t -> out.println("\nYour Throw card:\n" + CardFormatter.format(t)));
        out.println("Your drafted cards:\n" + CardFormatter.formatList(v.drafted()));
        v.opponentsDrafted().forEach((p, cards) ->
                out.println(p + " has drafted:\n" + CardFormatter.formatList(cards)));
        out.println("Choose a card to DRAFT.");
        return pickCard(v);
    }

    @Override
    public Optional<String> chooseOption(ChoiceRequest r) {
        out.println("\nYour seven cards this round:\n" + CardFormatter.formatList(r.roundCards()));
        out.println("Optional category '" + r.ruleName() + "' (you may score one):");
        r.optionsWithPoints().forEach((name, pts) -> out.println("  " + name + " -> " + pts + " points"));
        while (true) {
            out.print("Type an option or NONE > ");
            out.flush();
            String line = readLine();
            if (line.isEmpty() || line.equalsIgnoreCase("NONE")) {
                return Optional.empty();
            }
            for (Map.Entry<String, Integer> e : r.optionsWithPoints().entrySet()) {
                if (e.getKey().equalsIgnoreCase(line)) {
                    return Optional.of(e.getKey());
                }
            }
            out.println("Not an option, try again.");
        }
    }

    private String pickCard(PlayerView v) {
        out.println("Your hand:\n" + CardFormatter.formatList(v.hand()));
        while (true) {
            out.print("Type the letter of a card > ");
            out.flush();
            String line = readLine();
            for (Card c : v.hand()) {
                if (c.siteId().equalsIgnoreCase(line)) {
                    return c.siteId();
                }
            }
            out.println("That card is not in your hand, try again.");
        }
    }

    private String readLine() {
        try {
            String line = in.readLine();
            if (line == null) {
                throw new IllegalStateException("Input closed");
            }
            return line.trim();
        } catch (IOException e) {
            throw new IllegalStateException("Could not read input", e);
        }
    }
}
