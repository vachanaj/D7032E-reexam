package boomerang.rules;

/** Core rules: hands go to the next player, the final card goes to the previous player. */
public final class LeftOnlyPassing implements PassingStrategy {
    @Override
    public int handRecipient(int seat, int n, int round) {
        return Math.floorMod(seat + 1, n);
    }

    @Override
    public int catchRecipient(int seat, int n, int round) {
        return Math.floorMod(seat - 1, n);
    }
}
