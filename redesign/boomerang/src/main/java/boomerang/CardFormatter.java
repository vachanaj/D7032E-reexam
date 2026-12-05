package boomerang;

import java.util.List;

/** Turns cards into the text table shown to players (kept out of Card/Player: single responsibility). */
public final class CardFormatter {
    private CardFormatter() { }

    public static String format(List<Card> cards) {
        if (cards.isEmpty()) return "(no cards)";
        StringBuilder sb = new StringBuilder(String.format("%27s", "Site [letter] (nr):  "));
        for (Card c : cards) sb.append(String.format("%-35s", c.name + " [" + c.letter + "] (" + c.number + ")"));
        sb.append("\n").append(String.format("%27s", "Region:  "));
        for (Card c : cards) sb.append(String.format("%-35s", c.region));
        sb.append("\n").append(String.format("%27s", "Collections:  "));
        for (Card c : cards) sb.append(String.format("%-35s", c.collections));
        sb.append("\n").append(String.format("%27s", "Animals:  "));
        for (Card c : cards) sb.append(String.format("%-35s", c.animals));
        sb.append("\n").append(String.format("%27s", "Activities:  "));
        for (Card c : cards) sb.append(String.format("%-35s", c.activities));
        return sb.toString();
    }
}
