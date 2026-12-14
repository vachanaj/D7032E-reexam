package boomerang.network;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;

import boomerang.core.GameEngine;
import boomerang.event.Standings;
import boomerang.edition.EditionDefinition;
import boomerang.model.PlayerId;
import boomerang.player.BotController;
import boomerang.player.PlayerController;
import boomerang.rules.Dealer;
import boomerang.rules.LeftOnlyPassing;
import boomerang.rules.RandomShuffler;
import boomerang.ui.EventFormatter;

/**
 * Waits for the human clients, fills the remaining seats with bots and runs one game.
 * The server hosts no player itself (allowed by the exam). The ServerSocket is injected so tests
 * can bind to an ephemeral port.
 */
public final class GameServer {
    private final ServerSocket serverSocket;
    private final int humans;
    private final int totalPlayers;
    private final EditionDefinition edition;
    private final long seed;
    private final Consumer<String> log;

    public GameServer(ServerSocket serverSocket, int humans, int totalPlayers,
                      EditionDefinition edition, long seed, Consumer<String> log) {
        if (totalPlayers < GameEngine.MIN_PLAYERS || totalPlayers > GameEngine.MAX_PLAYERS) {
            throw new IllegalArgumentException("Total players must be 2 to 4");
        }
        if (humans < 0 || humans > totalPlayers) {
            throw new IllegalArgumentException("Human players must be between 0 and " + totalPlayers);
        }
        this.serverSocket = serverSocket;
        this.humans = humans;
        this.totalPlayers = totalPlayers;
        this.edition = edition;
        this.seed = seed;
        this.log = log;
    }

    public Standings run() throws IOException {
        List<PlayerId> players = new ArrayList<>();
        Map<PlayerId, PlayerController> controllers = new LinkedHashMap<>();
        List<Transport> transports = new ArrayList<>();
        Random random = new Random(seed);

        try {
            for (int i = 1; i <= humans; i++) {
                log.accept("Waiting for player " + i + " of " + humans + " on port " + serverSocket.getLocalPort());
                Socket socket = serverSocket.accept();
                Transport transport = new TcpTransport(socket);
                transports.add(transport);
                PlayerId id = new PlayerId("Player-" + i);
                transport.send(new Message.Welcome(id.value(), edition.name()));
                players.add(id);
                controllers.put(id, new RemoteController(transport));
                log.accept("Connected: " + id);
            }
            for (int i = 1; players.size() < totalPlayers; i++) {
                PlayerId id = new PlayerId("Bot-" + i);
                players.add(id);
                controllers.put(id, new BotController(random));
            }
            GameEngine engine = new GameEngine(edition, new LeftOnlyPassing(),
                    new Dealer(new RandomShuffler(random), true), e -> log.accept(EventFormatter.format(e)));
            return engine.play(players, controllers);
        } finally {
            transports.forEach(Transport::close);
        }
    }
}
