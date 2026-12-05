package boomerang;

import java.util.*;

/** A participant's cards, score sheet and communication channel. Holds no game rules. */
public class Player {
    private final int id;
    private final IClient client;
    private final List<Card> hand = new ArrayList<>();
    private final List<Card> draft = new ArrayList<>();
    private final ScoreSheet scoreSheet = new ScoreSheet();

    public Player(int id, IClient client) {
        this.id = id;
        this.client = Objects.requireNonNull(client);
    }

    public int getId() { return id; }
    public ScoreSheet getScoreSheet() { return scoreSheet; }
    public List<Card> getHand() { return Collections.unmodifiableList(hand); }
    public List<Card> getDraft() { return Collections.unmodifiableList(draft); }

    public void addToHand(Card card) { hand.add(card); }

    public void setHand(List<Card> cards) {
        hand.clear();
        hand.addAll(cards);
    }

    /** Moves a card from the hand to the draft. */
    public void addCardToDraft(Card card) {
        if (!hand.remove(card)) throw new IllegalArgumentException(card + " is not in player " + id + "'s hand");
        draft.add(card);
    }

    /** Moves the single remaining hand card into the draft; it becomes the Catch card. */
    public void claimCatchCard() {
        if (hand.size() != 1) throw new IllegalStateException("Expected exactly one card left, found " + hand.size());
        draft.add(hand.remove(0));
    }

    public Card getThrowCard() { return draft.get(0); }
    public Card getCatchCard() { return draft.get(draft.size() - 1); }

    /** Case-insensitive lookup of a hand card by its letter; null if absent. */
    public Card findInHand(String letter) {
        if (letter == null) return null;
        String wanted = letter.trim();
        for (Card c : hand) if (c.letter.equalsIgnoreCase(wanted)) return c;
        return null;
    }

    public void resetForRound() {
        hand.clear();
        draft.clear();
    }

    public void sendMessage(String message) { client.sendMessage(message); }

    public String readMessage() {
        String message = client.receiveMessage();
        if (message == null) throw new NetworkException("Player " + id + " sent no input");
        return message;
    }
}
