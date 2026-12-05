package boomerang;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

/** TCP implementation of {@link IServer}. */
public class SocketServer implements IServer {
    public static final int DEFAULT_PORT = 2048;

    private final int port;
    private ServerSocket serverSocket;
    private final List<SocketClient> connections = new ArrayList<>();

    public SocketServer() { this(DEFAULT_PORT); }
    public SocketServer(int port) { this.port = port; }

    @Override
    public List<IClient> acceptConnections(int totalExpected) {
        if (totalExpected < 0) throw new IllegalArgumentException("totalExpected must be >= 0");
        List<IClient> accepted = new ArrayList<>();
        if (totalExpected == 0) return accepted;
        try {
            if (serverSocket == null) serverSocket = new ServerSocket(port);
            while (accepted.size() < totalExpected) {
                Socket socket = serverSocket.accept();
                SocketClient client = new SocketClient(socket);
                connections.add(client);
                accepted.add(client);
                client.sendMessage("Connected to the server. Waiting for the game to start...");
                System.out.println("Remote player " + accepted.size() + " connected from " + socket.getInetAddress());
            }
        } catch (IOException e) {
            throw new NetworkException("Could not accept connections on port " + port, e);
        }
        return accepted;
    }

    @Override
    public void broadcast(String message) {
        for (SocketClient c : connections) c.sendMessage(message);
    }

    @Override
    public void close() {
        for (SocketClient c : connections) c.close();
        connections.clear();
        if (serverSocket != null) {
            try { serverSocket.close(); } catch (IOException ignored) { }
            serverSocket = null;
        }
    }
}
