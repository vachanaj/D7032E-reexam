package boomerang;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import boomerang.core.GameEngine;
import boomerang.edition.australia.AustraliaEdition;
import boomerang.model.PlayerId;
import boomerang.network.GameClient;
import boomerang.network.GameServer;
import boomerang.network.TcpTransport;
import boomerang.player.BotController;
import boomerang.player.PlayerController;
import boomerang.rules.Dealer;
import boomerang.rules.LeftOnlyPassing;
import boomerang.rules.RandomShuffler;
import boomerang.ui.ConsoleController;
import boomerang.ui.ConsoleListener;

/** Command line entry point. See usage() for the modes. */
public final class Main {
    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            usage();
            return;
        }
        switch (args[0]) {
            case "bots" -> local(0, intArg(args, 1, 3), longArg(args, 2));
            case "solo" -> local(1, intArg(args, 1, 2), longArg(args, 2));
            case "server" -> server(intArg(args, 1, 5000), intArg(args, 2, 1), intArg(args, 3, 2), longArg(args, 4));
            case "client" -> client(args.length > 1 ? args[1] : "localhost", intArg(args, 2, 5000));
            default -> usage();
        }
    }

    private static void usage() {
        System.out.println("""
                Usage:
                  bots   [players=3] [seed]                 all-bot game
                  solo   [players=2] [seed]                 you (console) against bots
                  server [port=5000] [humans=1] [total=2] [seed]   host a game, bots fill empty seats
                  client [host=localhost] [port=5000]       join a server from the console""");
    }

    private static void local(int humans, int total, long seed) {
        Random random = new Random(seed);
        List<PlayerId> players = new ArrayList<>();
        Map<PlayerId, PlayerController> controllers = new LinkedHashMap<>();
        BufferedReader stdin = new BufferedReader(new InputStreamReader(System.in));
        for (int i = 1; i <= total; i++) {
            boolean human = i <= humans;
            PlayerId id = new PlayerId((human ? "You-" : "Bot-") + i);
            players.add(id);
            controllers.put(id, human ? new ConsoleController(stdin, System.out) : new BotController(random));
        }
        new GameEngine(new AustraliaEdition(), new LeftOnlyPassing(),
                new Dealer(new RandomShuffler(random), true), new ConsoleListener(System.out))
                .play(players, controllers);
    }

    private static void server(int port, int humans, int total, long seed) throws IOException {
        try (ServerSocket socket = new ServerSocket(port)) {
            new GameServer(socket, humans, total, new AustraliaEdition(), seed, System.out::println).run();
        }
    }

    private static void client(String host, int port) throws IOException {
        BufferedReader stdin = new BufferedReader(new InputStreamReader(System.in));
        try (TcpTransport transport = new TcpTransport(new Socket(host, port))) {
            new GameClient(transport, new ConsoleController(stdin, System.out), System.out::println).run();
        }
    }

    private static int intArg(String[] a, int i, int def) {
        return a.length > i ? Integer.parseInt(a[i]) : def;
    }

    private static long longArg(String[] a, int i) {
        return a.length > i ? Long.parseLong(a[i]) : System.nanoTime();
    }
}
