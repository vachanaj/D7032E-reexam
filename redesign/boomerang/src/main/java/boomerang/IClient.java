package boomerang;

/**
 * Abstraction of one participant's communication channel (Dependency Inversion).
 * The game engine only talks to players through this interface, so a socket,
 * a console, a bot or a test mock can be swapped in without touching game logic.
 */
public interface IClient {

    /** Marker that ends every "choose a card" prompt; followed by the valid letters and "]". */
    String OPTIONS_PREFIX = "Options: [";

    /** Marker that ends every yes/no prompt. */
    String YES_NO_HINT = "(Y/N)";

    /** Show a message to the participant. */
    void sendMessage(String message);

    /**
     * Block until the participant has entered one line of input and return it.
     * @throws NetworkException if the participant can no longer be reached
     */
    String receiveMessage();
}
