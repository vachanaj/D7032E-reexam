package boomerang;

import static boomerang.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Requirements 1-9 and 11-12: setup, dealing, drafting, passing and the full game loop. */
class RulesTest {

    // ---------------------------------------------------------------- Requirement 1
    @Test void req1_rejectsFewerThanTwoPlayers() {
        assertThrows(IllegalArgumentException.class, () -> newGame(1, 1));
        assertThrows(IllegalArgumentException.class, () -> newGame(0, 1));
    }

    @Test void req1_rejectsMoreThanFourPlayers() {
        assertThrows(IllegalArgumentException.class, () -> newGame(5, 1));
    }

    @ParameterizedTest @ValueSource(ints = {2, 3, 4})
    void req1_acceptsTwoToFourPlayers(int n) {
        assertEquals(n, newGame(n, 1).getPlayers().size());
        assertTrue(Game.isValidPlayerCount(n));
    }

    // ---------------------------------------------------------------- Requirement 2
    @Test void req2_deckHas28UniqueCards() {
        BoomerangAustralia g = newGame(2, 1);
        assertEquals(28, g.getDeck().size());
        Set<String> letters = g.getDeck().stream().map(c -> c.letter).collect(Collectors.toSet());
        assertEquals(28, letters.size());
        assertEquals(new HashSet<>(Arrays.asList("ABCDEFGHIJKLMNOPQRSTUVWXYZ*-".split(""))), letters);
    }

    @Test void req2_everyCardHasNameLetterNumberAndExactlyTwoSymbols() {
        for (Card c : newGame(2, 1).getDeck()) {
            assertFalse(c.name.isEmpty());
            assertFalse(c.region.isEmpty());
            assertTrue(c.number >= 1 && c.number <= 7, c + " number");
            int symbols = (c.collections.isEmpty() ? 0 : 1) + (c.animals.isEmpty() ? 0 : 1) + (c.activities.isEmpty() ? 0 : 1);
            assertEquals(2, symbols, c + " should have two symbols");
        }
    }

    @Test void req2_cardContentMatchesTheRuleTable() {
        BoomerangAustralia g = newGame(2, 1);
        Card uluru = card(g, "E");
        assertEquals("Uluru", uluru.name);
        assertEquals("Northern Territory", uluru.region);
        assertEquals(4, uluru.number);
        assertEquals("Emus", uluru.animals);
        assertEquals("Indigenous Culture", uluru.activities);
        Card richmond = card(g, "-");
        assertEquals("Tasmania", richmond.region);
        assertEquals(7, richmond.number);
        assertEquals("Kangaroos", richmond.animals);
        assertEquals("Swimming", richmond.activities);
    }

    @Test void req2_sevenRegionsWithFourSitesEach() {
        Map<String, Long> perRegion = newGame(2, 1).getDeck().stream()
                .collect(Collectors.groupingBy(c -> c.region, Collectors.counting()));
        assertEquals(7, perRegion.size());
        perRegion.values().forEach(n -> assertEquals(4L, n));
    }

    // ---------------------------------------------------------------- Requirement 3
    private static List<String> handLetters(Player p) {
        return p.getHand().stream().map(c -> c.letter).collect(Collectors.toList());
    }

    @Test void req3_deckIsShuffledAndSeedControlsTheOrder() {
        BoomerangAustralia a = newGame(4, 1), b = newGame(4, 1), c = newGame(4, 2);
        a.dealCards(); b.dealCards(); c.dealCards();
        assertEquals(handLetters(a.getPlayers().get(0)), handLetters(b.getPlayers().get(0)));
        assertNotEquals(handLetters(a.getPlayers().get(0)), handLetters(c.getPlayers().get(0)));
        List<String> unshuffled = a.getDeck().subList(0, 7).stream().map(x -> x.letter).collect(Collectors.toList());
        assertNotEquals(unshuffled, handLetters(a.getPlayers().get(0)));
    }

    // ---------------------------------------------------------------- Requirement 4
    @ParameterizedTest @ValueSource(ints = {2, 3, 4})
    void req4_everyPlayerGetsSevenDistinctCards(int n) {
        BoomerangAustralia g = newGame(n, 3);
        g.dealCards();
        Set<Card> all = new HashSet<>();
        for (Player p : g.getPlayers()) {
            assertEquals(7, p.getHand().size());
            all.addAll(p.getHand());
        }
        assertEquals(n * 7, all.size(), "no card may be dealt twice");
    }

    // ---------------------------------------------------------------- Requirement 5 / 7
    @Test void req5_throwCardIsHiddenButLaterPicksAreShown() {
        BoomerangAustralia g = newGame(3, 5);
        g.dealCards();
        g.playDraftingPhase();
        Player p0 = g.getPlayers().get(0);
        Card secret = p0.getDraft().get(0);
        List<String> shown = clientOf(g, 1).sent.stream()
                .filter(m -> m.startsWith("Player 0 has drafted:")).collect(Collectors.toList());
        assertEquals(5, shown.size(), "revealed after each pick except the first");
        String throwText = secret.name + " [" + secret.letter + "]";
        for (String m : shown) assertFalse(m.contains(throwText), "Throw card leaked: " + m);
        Card second = p0.getDraft().get(1);
        assertTrue(shown.get(0).contains(second.name + " [" + second.letter + "]"));
    }

    @Test void req5_throwCardIsRevealedWhenTheRoundEnds() {
        BoomerangAustralia g = newGame(2, 5);
        g.dealCards();
        g.playDraftingPhase();
        g.collectCatchCards();
        g.revealFullDrafts();
        Card secret = g.getPlayers().get(0).getThrowCard();
        assertTrue(clientOf(g, 1).sent.stream().anyMatch(
                m -> m.startsWith("Player 0's full draft") && m.contains(secret.name + " [" + secret.letter + "]")));
    }

    @Test @Timeout(20)
    void req7_allPlayersChooseAtTheSameTime() {
        // Every client blocks until all three have been asked. A sequential game would deadlock and time out.
        CountDownLatch allAsked = new CountDownLatch(3);
        Runnable rendezvous = () -> {
            allAsked.countDown();
            try {
                if (!allAsked.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("players were asked one at a time");
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        };
        List<IClient> clients = new ArrayList<>();
        for (int i = 0; i < 3; i++) clients.add(MockClient.autopilot(i).beforeReply(rendezvous));
        BoomerangAustralia g = newGame(clients);
        g.dealCards();
        g.collectDraftChoices();
        for (Player p : g.getPlayers()) assertEquals(1, p.getDraft().size());
    }

    @Test void req7_invalidInputIsRejectedAndAskedAgain() {
        MockClient client = MockClient.scripted("Q", "", "b");
        List<IClient> clients = List.of(client, MockClient.autopilot(1));
        BoomerangAustralia g = newGame(clients);
        Player p = g.getPlayers().get(0);
        p.addToHand(card(g, "A"));
        p.addToHand(card(g, "B"));
        Card chosen = g.askForCard(p);
        assertEquals("B", chosen.letter, "letters are case-insensitive");
        assertEquals(3, client.inputsRequested);
        assertTrue(client.sent.stream().filter(m -> m.contains("not one of the cards")).count() == 2);
    }

    // ---------------------------------------------------------------- Requirement 6 / 9
    @ParameterizedTest @ValueSource(ints = {2, 3, 4})
    void req6_remainingCardsGoToTheNextPlayer(int n) {
        BoomerangAustralia g = newGame(n, 1);
        for (int i = 0; i < n; i++) assertEquals((i + 1) % n, g.getPassTargetIndex(i, 0, false));
        // the last player passes to the first
        assertEquals(0, g.getPassTargetIndex(n - 1, 0, false));
    }

    @Test void req6_handsAreActuallyMovedToTheNextPlayer() {
        BoomerangAustralia g = newGame(3, 1);
        String[] letters = {"A", "B", "C"};
        for (int i = 0; i < 3; i++) g.getPlayers().get(i).setHand(List.of(card(g, letters[i])));
        g.passHands(false);
        for (int i = 0; i < 3; i++)
            assertEquals(letters[(i + 2) % 3], g.getPlayers().get(i).getHand().get(0).letter);
    }

    @ParameterizedTest @ValueSource(ints = {2, 3, 4})
    void req9_finalCardGoesToThePreviousPlayer(int n) {
        BoomerangAustralia g = newGame(n, 1);
        for (int i = 0; i < n; i++) assertEquals((i - 1 + n) % n, g.getPassTargetIndex(i, 0, true));
        assertEquals(n - 1, g.getPassTargetIndex(0, 0, true), "the first player passes to the last");
    }

    @Test void req9_finalCardsAreMovedToThePreviousPlayer() {
        BoomerangAustralia g = newGame(3, 1);
        String[] letters = {"A", "B", "C"};
        for (int i = 0; i < 3; i++) g.getPlayers().get(i).setHand(List.of(card(g, letters[i])));
        g.passHands(true);
        for (int i = 0; i < 3; i++)
            assertEquals(letters[(i + 1) % 3], g.getPlayers().get(i).getHand().get(0).letter);
    }

    @Test void req13_passingDirectionCanBeChangedBySubclassing() {
        List<IClient> clients = List.of(MockClient.autopilot(1), MockClient.autopilot(2), MockClient.autopilot(3));
        BoomerangAustralia alternating = new BoomerangAustralia(new MockServer(), clients, new Random(1)) {
            @Override protected int getPassTargetIndex(int i, int round, boolean finalCard) {
                int n = players.size();
                if (finalCard) return (i + 1) % n;
                return round % 2 == 0 ? (i + 1) % n : (i - 1 + n) % n;
            }
        };
        alternating.currentRound = 1;
        assertEquals(2, alternating.getPassTargetIndex(0, 1, false));
        alternating.currentRound = 0;
        assertEquals(1, alternating.getPassTargetIndex(0, 0, false));
    }

    // ---------------------------------------------------------------- Requirement 8
    @ParameterizedTest @ValueSource(ints = {2, 3, 4})
    void req8_afterSixPicksEachPlayerHasSixDraftedCardsAndOneInHand(int n) {
        BoomerangAustralia g = newGame(n, 9);
        g.dealCards();
        g.playDraftingPhase();
        Set<Card> all = new HashSet<>();
        for (Player p : g.getPlayers()) {
            assertEquals(6, p.getDraft().size());
            assertEquals(1, p.getHand().size());
            all.addAll(p.getDraft());
            all.addAll(p.getHand());
        }
        assertEquals(n * 7, all.size(), "cards must be neither lost nor duplicated while passing");
    }

    @Test void req9_theLastCardBecomesTheCatchCard() {
        BoomerangAustralia g = newGame(3, 9);
        g.dealCards();
        g.playDraftingPhase();
        Map<Player, Card> lastCard = new HashMap<>();
        for (Player p : g.getPlayers()) lastCard.put(p, p.getHand().get(0));
        g.collectCatchCards();
        for (Player p : g.getPlayers()) {
            assertEquals(7, p.getDraft().size());
            assertTrue(p.getHand().isEmpty());
            assertEquals(lastCard.get(p), p.getCatchCard());
        }
    }

    // ---------------------------------------------------------------- Requirements 11 + 12 (whole game)
    @ParameterizedTest @ValueSource(ints = {2, 3, 4})
    @Timeout(30)
    void req11_12_fullGameHasFourRoundsAndAnnouncesAWinner(int n) {
        BoomerangAustralia g = newGame(n, 42);
        g.startGame();
        for (int i = 0; i < n; i++) {
            MockClient c = clientOf(g, i);
            assertEquals(4, c.sent.stream().filter(m -> m.contains("=== Round")).count());
            assertTrue(c.sent.get(c.sent.size() - 1).startsWith("The winner")
                    || c.sent.get(c.sent.size() - 1).startsWith("The winners"));
            Player p = g.getPlayers().get(i);
            assertEquals(7, p.getDraft().size(), "the last round's draft is kept for inspection");
            assertTrue(p.getScoreSheet().getSitesScore() <= 28);
            assertEquals(0, p.getScoreSheet().getRegionBonus() % BoomerangAustralia.REGION_BONUS);
        }
        int bonusPoints = g.getPlayers().stream().mapToInt(p -> p.getScoreSheet().getRegionBonus()).sum();
        assertTrue(bonusPoints >= BoomerangAustralia.REGION_BONUS * g.getClaimedRegions().size());
        assertFalse(g.determineWinners().isEmpty());
    }

    @Test void req12_aSiteOnlyScoresOncePerGameAcrossRounds() {
        BoomerangAustralia g = newGame(2, 42);
        g.startGame();
        for (Player p : g.getPlayers())
            assertEquals(p.getScoreSheet().getVisitedSites().size(), p.getScoreSheet().getSitesScore());
    }

    @Test void req12_serverIsClosedWhenTheGameEnds() {
        MockServer server = new MockServer();
        List<IClient> clients = List.of(MockClient.autopilot(1), MockClient.autopilot(2));
        new BoomerangAustralia(server, clients, new Random(1)).startGame();
        assertTrue(server.closed);
    }

    // ---------------------------------------------------------------- Error handling
    @Test @Timeout(20)
    void lostConnectionAbortsTheGameAndNotifiesTheOthers() {
        IClient broken = new IClient() {
            @Override public void sendMessage(String message) { }
            @Override public String receiveMessage() { throw new NetworkException("player vanished"); }
        };
        MockClient healthy = MockClient.autopilot(1);
        MockServer server = new MockServer();
        BoomerangAustralia g = new BoomerangAustralia(server, List.of(broken, healthy), new Random(1));
        assertThrows(NetworkException.class, g::startGame);
        assertTrue(healthy.sent.stream().anyMatch(m -> m.contains("aborted")));
        assertTrue(server.closed);
    }

    @Test void clientsCannotBeNullAndPlayerCountIsChecked() {
        assertThrows(NullPointerException.class, () -> new BoomerangAustralia(new MockServer(), null));
        assertThrows(NullPointerException.class, () -> new BoomerangAustralia(null, List.of()));
    }
}
