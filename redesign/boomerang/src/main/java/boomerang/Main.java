package boomerang;

import java.util.ArrayList;
import java.util.List;

/**
 * Entry point.
 * <pre>
 *   server: java boomerang.Main [#humans] [#bots]     (humans + bots must be 2-4)
 *   client: java boomerang.Main [server-ip]
 * </pre>
 * The first human plays in the server's own terminal; the other humans connect as remote clients.
 */
public class Main {
    public static void main(String[] args) {
        try {
            if (args.length == 1) {
                new GameClient(args[0]).run();
            } else if (args.length == 2) {
                runServer(Integer.parseInt(args[0]), Integer.parseInt(args[1]));
            } else {
                usage();
            }
        } catch (NumberFormatException e) {
            usage();
        } catch (NetworkException e) {
            System.err.println("Network error: " + e.getMessage());
        }
    }

    private static void runServer(int humans, int bots) {
        if (humans < 0 || bots < 0 || !Game.isValidPlayerCount(humans + bots)) {
            usage();
            return;
        }
        SocketServer server = new SocketServer();
        List<IClient> clients = new ArrayList<>();
        if (humans > 0) clients.add(new ConsoleClient());
        for (int i = 0; i < bots; i++) clients.add(new BotClient());
        int remote = Math.max(0, humans - 1);
        if (remote > 0) System.out.println("Waiting for " + remote + " remote player(s) on port " + SocketServer.DEFAULT_PORT + "...");
        clients.addAll(server.acceptConnections(remote));
        server.broadcast("All players are connected. The game starts now!");
        BoomerangAustralia game = new BoomerangAustralia(server, clients);
        game.startGame();
        if (humans == 0) {   // nobody was watching in this terminal, so print the outcome here
            for (Player p : game.getPlayers())
                System.out.println("Player " + p.getId() + ": " + p.getScoreSheet().summary());
            System.out.println("Winner(s): " + game.determineWinners().stream().map(w -> String.valueOf(w.getId())).toList());
        }
    }

    private static void usage() {
        System.out.println("This game is for a total of 2-4 players/bots");
        System.out.println("Server syntax: java boomerang.Main numHumans numBots");
        System.out.println("Client syntax: java boomerang.Main serverIP");
    }
}
