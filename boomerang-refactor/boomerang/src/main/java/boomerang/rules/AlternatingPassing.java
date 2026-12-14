package boomerang.rules;

/** Optional direction variant (requirement 13): both directions flip every even-numbered round. */
public final class AlternatingPassing implements PassingStrategy {
    @Override
    public int handRecipient(int seat, int n, int round) {
        return Math.floorMod(seat + step(round), n);
    }

    @Override
    public int catchRecipient(int seat, int n, int round) {
        return Math.floorMod(seat - step(round), n);
    }

    private int step(int round) {
        return round % 2 == 0 ? -1 : 1;
    }
}
