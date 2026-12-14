package boomerang.exception;

/** Thrown when a controller or caller attempts something the rules forbid. */
public class GameRuleException extends RuntimeException {
    public GameRuleException(String message) {
        super(message);
    }
}
