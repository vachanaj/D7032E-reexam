package boomerang;

import java.io.*;
import java.net.Socket;

/**
 * Server-side handle of one remote participant, speaking a tiny length-prefixed UTF protocol:
 * <ul>
 *   <li>ordinary text  -> the remote program just prints it</li>
 *   <li>{@link #INPUT_REQUEST} -> the remote program reads a line from its user and replies</li>
 *   <li>{@link #GAME_OVER} -> the remote program exits</li>
 * </ul>
 */
public class SocketClient implements IClient, Closeable {
    public static final String INPUT_REQUEST = "\u0001INPUT_REQUEST";
    public static final String GAME_OVER = "\u0001GAME_OVER";

    private final Socket socket;
    private final DataInputStream inStream;
    private final DataOutputStream outStream;

    public SocketClient(Socket socket) throws IOException {
        this.socket = socket;
        this.outStream = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        this.inStream = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
    }

    @Override
    public synchronized void sendMessage(String message) {
        write(message);
    }

    @Override
    public synchronized String receiveMessage() {
        write(INPUT_REQUEST);
        try {
            return inStream.readUTF();
        } catch (IOException e) {
            throw new NetworkException("Lost connection to a remote player", e);
        }
    }

    @Override
    public synchronized void close() {
        try { write(GAME_OVER); } catch (NetworkException ignored) { /* already gone */ }
        try { socket.close(); } catch (IOException ignored) { }
    }

    private void write(String text) {
        try {
            outStream.writeUTF(text);
            outStream.flush();
        } catch (IOException e) {
            throw new NetworkException("Lost connection to a remote player", e);
        }
    }
}
