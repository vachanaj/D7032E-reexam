package boomerang;

/** Unchecked exception signalling that a participant could not be reached or sent invalid data. */
public class NetworkException extends RuntimeException {
    public NetworkException(String message) { super(message); }
    public NetworkException(String message, Throwable cause) { super(message, cause); }
}
