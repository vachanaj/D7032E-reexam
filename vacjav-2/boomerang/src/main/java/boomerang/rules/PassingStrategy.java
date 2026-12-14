package boomerang.rules;

/** Decides where hands and the final Catch card travel. Seats are indexes in player order. */
public interface PassingStrategy {
    /** Seat that receives the remaining hand of {@code seat}. */
    int handRecipient(int seat, int playerCount, int roundNumber);

    /** Seat that receives the last remaining card (the Catch card) of {@code seat}. */
    int catchRecipient(int seat, int playerCount, int roundNumber);
}
