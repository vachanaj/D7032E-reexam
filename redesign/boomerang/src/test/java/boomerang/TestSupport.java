package boomerang;

import java.util.*;

final class TestSupport {
    private TestSupport() { }

    static BoomerangAustralia newGame(int players, long seed) {
        List<IClient> clients = new ArrayList<>();
        for (int i = 0; i < players; i++) clients.add(MockClient.autopilot(seed + i));
        return new BoomerangAustralia(new MockServer(), clients, new Random(seed));
    }

    static BoomerangAustralia newGame(List<IClient> clients) {
        return new BoomerangAustralia(new MockServer(), clients, new Random(1));
    }

    static MockClient clientOf(Game g, int index) { return (MockClient) g.clients.get(index); }

    static Card card(BoomerangAustralia g, String letter) {
        for (Card c : g.getDeck()) if (c.letter.equals(letter)) return c;
        throw new IllegalArgumentException("No card " + letter);
    }

    /** Gives the player a finished draft made of the given letters, e.g. "A B C D E F H" (first = Throw, last = Catch). */
    static void setDraft(BoomerangAustralia g, Player p, String letters) {
        p.resetForRound();
        for (String l : letters.split(" ")) {
            Card c = card(g, l);
            p.addToHand(c);
            p.addCardToDraft(c);
        }
    }

    static List<Card> cards(BoomerangAustralia g, String letters) {
        List<Card> list = new ArrayList<>();
        for (String l : letters.split(" ")) list.add(card(g, l));
        return list;
    }
}
