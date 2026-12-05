package boomerang;

import java.util.*;

/** Test double for IServer: no sockets at all. */
class MockServer implements IServer {
    boolean closed = false;
    final List<String> broadcasts = new ArrayList<>();

    @Override public List<IClient> acceptConnections(int totalExpected) { return new ArrayList<>(); }
    @Override public void broadcast(String message) { broadcasts.add(message); }
    @Override public void close() { closed = true; }
}
