package boomerang;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import boomerang.core.GameEngine;
import boomerang.event.Standings;
import boomerang.edition.australia.AustraliaEdition;
import boomerang.model.Card;
import boomerang.model.PlayerId;
import boomerang.network.GameClient;
import boomerang.network.GameServer;
import boomerang.network.InMemoryTransport;
import boomerang.network.Message;
import boomerang.network.MessageCodec;
import boomerang.network.NetworkException;
import boomerang.network.RemoteController;
import boomerang.network.TcpTransport;
import boomerang.player.BotController;
import boomerang.player.ChoiceRequest;
import boomerang.player.PlayerController;
import boomerang.player.PlayerView;
import boomerang.rules.Dealer;
import boomerang.rules.LeftOnlyPassing;
import boomerang.rules.RandomShuffler;
import boomerang.ui.ConsoleController;

/** The network layer is replaceable; these tests pin down its contract. */
class NetworkTest {
    private final List<Card> deck = new AustraliaEdition().cards();

    private PlayerView sampleView() {
        Map<PlayerId, List<Card>> opp = new LinkedHashMap<>();
        opp.put(new PlayerId("Bot-1"), List.of(deck.get(4), deck.get(5)));
        return new PlayerView(new PlayerId("Player-1"), 2, deck.subList(0, 3),
                Optional.of(deck.get(10)), List.of(deck.get(7)), opp);
    }

    private Message roundTrip(Message m) {
        return MessageCodec.decode(MessageCodec.encode(m));
    }

    @Test
    void codecRoundTripsEveryMessageType() {
        assertEquals(new Message.Welcome("Player-1", "Boomerang Australia"),
                roundTrip(new Message.Welcome("Player-1", "Boomerang Australia")));
        assertEquals(new Message.Text("hello world"), roundTrip(new Message.Text("hello world")));
        assertEquals(new Message.Answer("*"), roundTrip(new Message.Answer("*")));
        assertEquals(new Message.Answer(""), roundTrip(new Message.Answer("")));
        assertEquals(new Message.GameOver("bye"), roundTrip(new Message.GameOver("bye")));
        assertEquals(new Message.PromptThrow(sampleView()), roundTrip(new Message.PromptThrow(sampleView())));
        assertEquals(new Message.PromptDraft(sampleView()), roundTrip(new Message.PromptDraft(sampleView())));

        Map<String, Integer> options = new LinkedHashMap<>();
        options.put("Indigenous Culture", 4);
        options.put("Swimming", 0);
        ChoiceRequest req = new ChoiceRequest("Activities", options, deck.subList(0, 7));
        assertEquals(new Message.PromptChoice(req), roundTrip(new Message.PromptChoice(req)));
    }

    @Test
    void codecHandlesEmptyViewsAndNoThrowCard() {
        PlayerView v = new PlayerView(new PlayerId("P"), 1, deck.subList(0, 7), Optional.empty(), List.of(), Map.of());
        assertEquals(new Message.PromptThrow(v), roundTrip(new Message.PromptThrow(v)));
    }

    @Test
    void codecPreservesFreeTextExactlyIncludingNewlinesAndReservedCharacters() {
        String tricky = "--- Round 4 ---\nPlayer-1: {Animals=9, Sites=3} = 12 | 100% done ~ #1; ok";
        assertEquals(new Message.Text(tricky), roundTrip(new Message.Text(tricky)));
        assertFalse(MessageCodec.encode(new Message.Text(tricky)).contains("\n"), "must stay on one wire line");
    }

    @Test
    void roundScoreTableOfEveryPlayerSurvivesTheWire() {
        Map<PlayerId, Map<String, Integer>> breakdown = new LinkedHashMap<>();
        breakdown.put(new PlayerId("Player-1"), new LinkedHashMap<>(Map.of("Animals", 9)));
        breakdown.put(new PlayerId("Bot-1"), new LinkedHashMap<>(Map.of("Animals", 3)));
        String text = boomerang.ui.EventFormatter.format(new boomerang.event.GameEvent.RoundScored(4, breakdown));

        String received = ((Message.Text) roundTrip(new Message.Text(text))).text();
        assertEquals(text, received);
        assertTrue(received.contains("Bot-1: {Animals=3} = 3"));
        assertEquals(3, received.split("\n").length, "header plus one line per player");
    }

    @Test
    void cardAndPlayerNamesWithReservedCharactersRoundTrip() {
        Card odd = new Card("A", "Cape|Sorell; \"Tas\"", "Reg:ion,1", 3, Map.of());
        PlayerView v = new PlayerView(new PlayerId("P=1"), 1, List.of(odd), Optional.empty(), List.of(),
                Map.of(new PlayerId("B#2"), List.of(odd)));
        assertEquals(new Message.PromptDraft(v), roundTrip(new Message.PromptDraft(v)));
    }

    @Test
    void codecRejectsGarbage() {
        assertThrows(NetworkException.class, () -> MessageCodec.decode(""));
        assertThrows(NetworkException.class, () -> MessageCodec.decode("NOPE|x"));
        assertThrows(NetworkException.class, () -> MessageCodec.decode("PROMPT_THROW|only|two"));
    }

    @Test
    void fullGameWithOneRemotePlayerOverInMemoryTransport() throws Exception {
        InMemoryTransport[] pair = InMemoryTransport.pair();
        List<String> clientOutput = new ArrayList<>();
        Random r = new Random(11);

        CompletableFuture<Void> client = CompletableFuture.runAsync(
                new GameClient(pair[1], new BotController(new Random(5)), clientOutput::add)::run);

        PlayerId remote = new PlayerId("Player-1"), bot = new PlayerId("Bot-1");
        Map<PlayerId, PlayerController> controllers = new LinkedHashMap<>();
        controllers.put(remote, new RemoteController(pair[0]));
        controllers.put(bot, new BotController(r));
        Standings s = new GameEngine(new AustraliaEdition(), new LeftOnlyPassing(),
                new Dealer(new RandomShuffler(r), true), e -> { }).play(List.of(remote, bot), controllers);

        client.get(10, TimeUnit.SECONDS); // client loop ended because GAME_OVER arrived
        assertEquals(2, s.totals().size());
        assertTrue(clientOutput.stream().anyMatch(l -> l.contains("Game over")));
        assertTrue(clientOutput.stream().anyMatch(l -> l.contains("Round 4")));
    }

    @Test
    void fullGameOverRealTcpSockets() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            List<String> serverLog = new ArrayList<>();
            List<String> clientOut = new ArrayList<>();
            GameServer server = new GameServer(socket, 1, 3, new AustraliaEdition(), 21L, serverLog::add);

            CompletableFuture<Standings> serverRun = CompletableFuture.supplyAsync(() -> {
                try { return server.run(); } catch (Exception e) { throw new RuntimeException(e); }
            });
            try (TcpTransport t = new TcpTransport(new Socket("localhost", socket.getLocalPort()))) {
                new GameClient(t, new BotController(new Random(3)), clientOut::add).run();
            }
            Standings s = serverRun.get(10, TimeUnit.SECONDS);

            assertEquals(3, s.totals().size());
            assertTrue(clientOut.get(0).startsWith("Connected as Player-1"));
            assertTrue(clientOut.get(clientOut.size() - 1).contains("Winner"));
            assertFalse(s.winners().isEmpty());
        }
    }

    @Test
    void consoleControllerRepromptsUntilInputIsValid() {
        BufferedReader in = new BufferedReader(new StringReader("zzz\n\nq\nA\n"));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ConsoleController c = new ConsoleController(in, new PrintStream(bytes));
        PlayerView v = new PlayerView(new PlayerId("P"), 1, deck.subList(0, 4), Optional.empty(), List.of(), Map.of());
        assertEquals("A", c.chooseThrow(v));
        assertTrue(bytes.toString().contains("not in your hand"));
    }

    @Test
    void consoleControllerOptionAcceptsNoneAndIsCaseInsensitive() {
        Map<String, Integer> options = Map.of("Swimming", 4);
        ChoiceRequest req = new ChoiceRequest("Activities", options, deck.subList(0, 7));
        ByteArrayOutputStream sink = new ByteArrayOutputStream();

        ConsoleController none = new ConsoleController(new BufferedReader(new StringReader("none\n")), new PrintStream(sink));
        assertEquals(Optional.empty(), none.chooseOption(req));

        ConsoleController pick = new ConsoleController(new BufferedReader(new StringReader("bogus\nswimming\n")), new PrintStream(sink));
        assertEquals(Optional.of("Swimming"), pick.chooseOption(req));
    }
}
