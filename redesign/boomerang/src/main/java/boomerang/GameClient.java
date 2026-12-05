package boomerang;

import java.io.*;
import java.net.Socket;
import java.util.Scanner;

/** The program a remote human runs: connects to the server, prints messages and forwards typed input. */
public class GameClient {
    private final String host;
    private final int port;

    public GameClient(String host) { this(host, SocketServer.DEFAULT_PORT); }
    public GameClient(String host, int port) { this.host = host; this.port = port; }

    public void run() {
        try (Socket socket = new Socket(host, port);
             DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
             DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
             Scanner keyboard = new Scanner(System.in)) {
            while (true) {
                String message = in.readUTF();
                if (SocketClient.GAME_OVER.equals(message)) {
                    System.out.println("Game over. Thanks for playing!");
                    return;
                } else if (SocketClient.INPUT_REQUEST.equals(message)) {
                    out.writeUTF(keyboard.nextLine());
                    out.flush();
                } else {
                    System.out.println(message);
                }
            }
        } catch (EOFException e) {
            System.err.println("The server closed the connection.");
        } catch (IOException e) {
            System.err.println("Could not talk to the server at " + host + ":" + port + " (" + e.getMessage() + ")");
        }
    }
}
