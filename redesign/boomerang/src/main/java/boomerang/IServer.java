package boomerang;

import java.util.List;

/** Lobby / connection management, separated from per-participant messaging (Interface Segregation). */
public interface IServer {

    /**
     * Wait until {@code totalExpected} remote participants have connected.
     * @return the connected participants, in connection order
     */
    List<IClient> acceptConnections(int totalExpected);

    /** Send a message to every participant that connected through this server. */
    void broadcast(String message);

    /** Release all network resources; remote participants are told the game is over. */
    void close();
}
