package boomerang.network;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** {@link Transport} over a TCP socket, one encoded message per line. */
public final class TcpTransport implements Transport {
    private final Socket socket;
    private final BufferedReader in;
    private final BufferedWriter out;

    public TcpTransport(Socket socket) {
        this.socket = socket;
        try {
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            this.out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new NetworkException("Could not open socket streams", e);
        }
    }

    @Override
    public synchronized void send(Message message) {
        try {
            out.write(MessageCodec.encode(message));
            out.newLine();
            out.flush();
        } catch (IOException e) {
            throw new NetworkException("Send failed", e);
        }
    }

    @Override
    public Message receive() {
        try {
            String line = in.readLine();
            if (line == null) {
                throw new NetworkException("Connection closed by peer");
            }
            return MessageCodec.decode(line);
        } catch (IOException e) {
            throw new NetworkException("Receive failed", e);
        }
    }

    @Override
    public void close() {
        try {
            socket.close();
        } catch (IOException ignored) {
            // nothing useful to do while closing
        }
    }
}
