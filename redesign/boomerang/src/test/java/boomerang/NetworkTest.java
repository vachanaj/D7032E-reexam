package boomerang;

import static org.junit.jupiter.api.Assertions.*;

import java.io.*;
import java.net.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class NetworkTest {

    @Test @Timeout(10)
    void socketClientSpeaksTheProtocol() throws Exception {
        try (ServerSocket listener = new ServerSocket(0);
             Socket remote = new Socket("127.0.0.1", listener.getLocalPort());
             Socket accepted = listener.accept()) {
            DataOutputStream remoteOut = new DataOutputStream(remote.getOutputStream());
            DataInputStream remoteIn = new DataInputStream(remote.getInputStream());
            SocketClient client = new SocketClient(accepted);

            client.sendMessage("hello");
            assertEquals("hello", remoteIn.readUTF());

            Thread user = new Thread(() -> {                    // plays the remote human
                try {
                    assertEquals(SocketClient.INPUT_REQUEST, remoteIn.readUTF());
                    remoteOut.writeUTF("C");
                    remoteOut.flush();
                } catch (IOException e) { throw new UncheckedIOException(e); }
            });
            user.start();
            assertEquals("C", client.receiveMessage());
            user.join();

            client.close();
            assertEquals(SocketClient.GAME_OVER, remoteIn.readUTF());
        }
    }

    @Test @Timeout(10)
    void aDisconnectedRemotePlayerSurfacesAsNetworkException() throws Exception {
        try (ServerSocket listener = new ServerSocket(0)) {
            Socket remote = new Socket("127.0.0.1", listener.getLocalPort());
            SocketClient client = new SocketClient(listener.accept());
            remote.close();
            assertThrows(NetworkException.class, client::receiveMessage);
            client.close();
        }
    }

    @Test @Timeout(10)
    void serverAcceptsTheExpectedNumberOfConnections() throws Exception {
        int port;
        try (ServerSocket probe = new ServerSocket(0)) { port = probe.getLocalPort(); }
        SocketServer server = new SocketServer(port);
        List<Socket> remotes = new ArrayList<>();
        Thread connector = new Thread(() -> {
            try {
                for (int i = 0; i < 2; i++) {
                    Socket s = null;
                    while (s == null) {
                        try { s = new Socket("127.0.0.1", port); } catch (ConnectException e) { Thread.sleep(50); }
                    }
                    remotes.add(s);
                }
            } catch (Exception e) { throw new RuntimeException(e); }
        });
        connector.start();
        List<IClient> accepted = server.acceptConnections(2);
        connector.join();
        assertEquals(2, accepted.size());
        server.close();
        for (Socket s : remotes) s.close();
    }

    @Test void zeroExpectedConnectionsOpensNoSocket() {
        assertTrue(new SocketServer(1).acceptConnections(0).isEmpty());
    }

    @Test void botAnswersWithALegalLetterOrYes() {
        BotClient bot = new BotClient(new Random(3));
        bot.sendMessage("Type the letter of the card to draft. " + IClient.OPTIONS_PREFIX + "B, *, -]");
        for (int i = 0; i < 20; i++) assertTrue(List.of("B", "*", "-").contains(bot.receiveMessage()));
        bot.sendMessage("Score Swimming (2 cards) for 2 points? " + IClient.YES_NO_HINT);
        assertEquals("Y", bot.receiveMessage());
    }
}
