package boomerang.network;

import java.io.Closeable;

/**
 * A bidirectional channel of typed messages. This is the only networking abstraction the game uses,
 * so replacing TCP (WebSockets, in-memory, ...) means writing one new implementation.
 */
public interface Transport extends Closeable {
    void send(Message message);

    /** Blocks until a message arrives. @throws NetworkException if the peer is gone */
    Message receive();

    @Override
    void close();
}
