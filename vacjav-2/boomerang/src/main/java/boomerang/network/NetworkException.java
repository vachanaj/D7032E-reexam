package boomerang.network;

/** Wraps I/O and protocol failures so the rest of the game never sees sockets or parsing details. */
public class NetworkException extends RuntimeException {
    public NetworkException(String message) { super(message); }

    public NetworkException(String message, Throwable cause) { super(message, cause); }
}
