package boomerang;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import boomerang.core.GameEngine;
import boomerang.event.GameEvent;
import boomerang.event.Standings;
import boomerang.edition.australia.AustraliaEdition;
import boomerang.exception.GameRuleException;
import boomerang.model.Card;
import boomerang.model.PlayerId;
import boomerang.player.BotController;
import boomerang.player.ChoiceRequest;
import boomerang.player.PlayerController;
import boomerang.player.PlayerView;
import boomerang.rules.AlternatingPassing;
import boomerang.rules.Dealer;
import boomerang.rules.LeftOnlyPassing;
import boomerang.rules.PassingStrategy;
import boomerang.rules.RandomShuffler;
import boomerang.rules.Shuffler;

/** Requirements 1-9 and 11: setup, dealing, hidden Throw, drafting, passing and the Catch card. */
class GameFlowTest {
    private final AustraliaEdition edition = new AustraliaEdition();

    private static List<PlayerId> ids(int n) {
        List<PlayerId> l = new ArrayList<>();
        for (int i = 1; i <= n; i++) l.add(new PlayerId("P" + i));
        return l;
    }

    private Map<PlayerId, PlayerController> bots(List<PlayerId> ids, long seed) {
        Random r = new Random(seed);
        Map<PlayerId, PlayerController> m = new LinkedHashMap<>();
        ids.forEach(id -> m.put(id, new BotController(r)));
        return m;
    }

    private GameEngine engine(PassingStrategy passing, Shuffler shuffler, boolean leftoversFirst, List<GameEvent> sink) {
        return new GameEngine(edition, passing, new Dealer(shuffler, leftoversFirst), sink::add);
    }

    /** Always picks the first card and remembers what it picked as Throw. */
    static class Recorder implements PlayerController {
        final List<String> throwIds = new ArrayList<>();
        final List<Integer> handSizesAtThrow = new ArrayList<>();
        final List<PlayerView> draftViews = new ArrayList<>();

        public String chooseThrow(PlayerView v) {
            handSizesAtThrow.add(v.hand().size());
            throwIds.add(v.hand().get(0).siteId());
            return v.hand().get(0).siteId();
        }
        public String chooseDraft(PlayerView v) { draftViews.add(v); return v.hand().get(0).siteId(); }
        public Optional<String> chooseOption(ChoiceRequest r) { return Optional.empty(); }
    }

    // ---- 1 ----
    @Test
    void req1_rejectsFewerThanTwoAndMoreThanFourPlayers() {
        GameEngine e = engine(new LeftOnlyPassing(), c -> c, true, new ArrayList<>());
        assertThrows(IllegalArgumentException.class, () -> e.play(ids(1), bots(ids(1), 1)));
        assertThrows(IllegalArgumentException.class, () -> e.play(ids(5), bots(ids(5), 1)));
    }

    @Test
    void req1_acceptsTwoThreeAndFourPlayers() {
        for (int n = 2; n <= 4; n++) {
            Standings s = engine(new LeftOnlyPassing(), new RandomShuffler(new Random(n)), true, new ArrayList<>())
                    .play(ids(n), bots(ids(n), n));
            assertEquals(n, s.totals().size());
            assertFalse(s.winners().isEmpty());
        }
    }

    // ---- 2 ----
    @Test
    void req2_deckHas28UniqueCardsInSevenRegionsOfFour() {
        List<Card> deck = edition.cards();
        assertEquals(28, deck.size());
        assertEquals(28, deck.stream().map(Card::siteId).distinct().count());
        assertEquals(7, edition.regions().size());
        edition.regions().forEach(r -> assertEquals(4, r.siteIds().size()));
        // every region's sites really are on cards of that region
        edition.regions().forEach(r -> r.siteIds().forEach(id ->
                assertEquals(r.name(), deck.stream().filter(c -> c.siteId().equals(id)).findFirst().get().region())));
    }

    // ---- 3 and 4 ----
    @Test
    void req3And4_shuffledThenSevenDistinctCardsPerPlayer() {
        boolean[] shuffled = {false};
        Shuffler marking = c -> { shuffled[0] = true; List<Card> l = new ArrayList<>(c); Collections.reverse(l); return l; };
        Dealer.Deal deal = new Dealer(marking, true).deal(edition.cards(), ids(3), List.of());
        assertTrue(shuffled[0]);
        Set<String> seen = new HashSet<>();
        deal.hands().values().forEach(h -> { assertEquals(7, h.size()); h.forEach(c -> assertTrue(seen.add(c.siteId()))); });
        assertEquals(7, deal.leftovers().size());
    }

    // ---- 5 ----
    @Test
    void req5_throwCardIsNeverVisibleInOpponentViews() {
        List<PlayerId> ids = ids(3);
        Map<PlayerId, PlayerController> controllers = new LinkedHashMap<>();
        Map<PlayerId, Recorder> rec = new LinkedHashMap<>();
        ids.forEach(id -> { Recorder r = new Recorder(); rec.put(id, r); controllers.put(id, r); });
        List<GameEvent> events = new ArrayList<>();
        engine(new LeftOnlyPassing(), new RandomShuffler(new Random(7)), true, events).play(ids, controllers);

        // No player's view of an opponent ever contains that opponent's Throw card for the round.
        for (PlayerId viewer : ids) {
            for (PlayerView v : rec.get(viewer).draftViews) {
                for (PlayerId opp : v.opponentsDrafted().keySet()) {
                    String oppThrow = rec.get(opp).throwIds.get(v.roundNumber() - 1);
                    assertFalse(v.opponentsDrafted().get(opp).stream().anyMatch(c -> c.siteId().equals(oppThrow)),
                            "Throw card leaked to " + viewer);
                }
            }
        }
    }

    // ---- 6, 7, 8, 9 ----
    @Test
    void req6To9_eachPlayerDraftsFiveCardsPlusOneCatchPerRound() {
        for (int n = 2; n <= 4; n++) {
            List<GameEvent> events = new ArrayList<>();
            engine(new LeftOnlyPassing(), new RandomShuffler(new Random(3)), true, events).play(ids(n), bots(ids(n), 3));
            long drafts = events.stream().filter(GameEvent.CardDrafted.class::isInstance).count();
            long catches = events.stream().filter(GameEvent.CatchAssigned.class::isInstance).count();
            assertEquals(n * 5 * 4, drafts, "5 drafted cards per player per round");
            assertEquals(n * 4, catches, "one Catch per player per round");
        }
    }

    @Test
    void req6And9_hands_goToNextPlayer_catchGoesToPreviousPlayer() {
        PassingStrategy p = new LeftOnlyPassing();
        assertEquals(1, p.handRecipient(0, 3, 1));
        assertEquals(0, p.handRecipient(2, 3, 1)); // last passes to first
        assertEquals(2, p.catchRecipient(0, 3, 1)); // first passes the card to the last
        assertEquals(0, p.catchRecipient(1, 3, 1));
    }

    @Test
    void req9_everyPlayersFinalCardIsDeliveredExactlyOnce() {
        List<GameEvent> events = new ArrayList<>();
        engine(new LeftOnlyPassing(), new RandomShuffler(new Random(5)), true, events).play(ids(4), bots(ids(4), 5));
        // within each round the 4 Catch cards are distinct (nobody got a duplicate)
        List<GameEvent.CatchAssigned> catches = events.stream()
                .filter(GameEvent.CatchAssigned.class::isInstance).map(GameEvent.CatchAssigned.class::cast).toList();
        for (int r = 0; r < 4; r++) {
            Set<String> ids = new HashSet<>();
            for (int i = 0; i < 4; i++) assertTrue(ids.add(catches.get(r * 4 + i).catchCard().siteId()));
        }
    }

    @Test
    void req13_alternatingVariantReversesEveryOtherRound() {
        PassingStrategy p = new AlternatingPassing();
        assertEquals(1, p.handRecipient(0, 3, 1));
        assertEquals(2, p.handRecipient(0, 3, 2));
        assertEquals(2, p.catchRecipient(0, 3, 1));
        assertEquals(1, p.catchRecipient(0, 3, 2));
    }

    // ---- 11 ----
    @Test
    void req11_freshSevenCardHandsAndReshuffleEachRound() {
        int[] calls = {0};
        Shuffler counting = c -> { calls[0]++; return c; };
        Recorder a = new Recorder(), b = new Recorder();
        PlayerId p1 = new PlayerId("P1"), p2 = new PlayerId("P2");
        engine(new LeftOnlyPassing(), counting, false, new ArrayList<>())
                .play(List.of(p1, p2), Map.of(p1, a, p2, b));
        assertEquals(4, calls[0], "deck shuffled once per round");
        assertEquals(List.of(7, 7, 7, 7), a.handSizesAtThrow);
    }

    @Test
    void req11_leftoverCardsAreDealtNextRoundWhenRulebookModeIsOn() {
        Shuffler identity = c -> c;
        Dealer dealer = new Dealer(identity, true);
        List<PlayerId> two = ids(2);
        Dealer.Deal r1 = dealer.deal(edition.cards(), two, List.of());
        Dealer.Deal r2 = dealer.deal(edition.cards(), two, r1.leftovers());
        Set<String> r2dealt = new HashSet<>();
        r2.hands().values().forEach(h -> h.forEach(c -> r2dealt.add(c.siteId())));
        r1.leftovers().forEach(c -> assertTrue(r2dealt.contains(c.siteId()), "leftover " + c.siteId()));
    }

    // ---- engine robustness ----
    @Test
    void illegalCardChoiceIsRejectedWithRuleException() {
        PlayerController cheater = new Recorder() {
            @Override public String chooseDraft(PlayerView v) { return "not-a-card"; }
        };
        List<PlayerId> two = ids(2);
        Map<PlayerId, PlayerController> m = new LinkedHashMap<>();
        m.put(two.get(0), cheater);
        m.put(two.get(1), new BotController(new Random(2)));
        assertThrows(GameRuleException.class,
                () -> engine(new LeftOnlyPassing(), c -> c, true, new ArrayList<>()).play(two, m));
    }

    @Test
    void sameSeedGivesSameResult() {
        Standings a = engine(new LeftOnlyPassing(), new RandomShuffler(new Random(99)), true, new ArrayList<>())
                .play(ids(3), bots(ids(3), 99));
        Standings b = engine(new LeftOnlyPassing(), new RandomShuffler(new Random(99)), true, new ArrayList<>())
                .play(ids(3), bots(ids(3), 99));
        assertEquals(a, b);
        assertNotEquals(0, a.totals().values().stream().mapToInt(Integer::intValue).sum());
    }

    // ---- 12: totals ----
    @Test
    void req12_finalTotalIsTheSumOfEveryCategoryOfEveryRound() {
        // Regression for the original bug where the last round's total dropped the Tourist Sites score.
        for (int n = 2; n <= 4; n++) {
            List<GameEvent> events = new ArrayList<>();
            Standings s = engine(new LeftOnlyPassing(), new RandomShuffler(new Random(n)), true, events)
                    .play(ids(n), bots(ids(n), n));
            Map<PlayerId, Integer> sums = new LinkedHashMap<>();
            for (GameEvent e : events) {
                if (e instanceof GameEvent.RoundScored rs) {
                    rs.breakdown().forEach((p, cats) ->
                            sums.merge(p, cats.values().stream().mapToInt(Integer::intValue).sum(), Integer::sum));
                    rs.breakdown().values().forEach(cats -> assertTrue(cats.containsKey("Tourist Sites")));
                }
            }
            assertEquals(sums, s.totals());
        }
    }

    // ---- 10e through the engine ----
    /** Always takes the first offered option and records every request it was shown. */
    static final class ActivityTaker extends Recorder {
        final List<ChoiceRequest> requests = new ArrayList<>();
        final List<String> taken = new ArrayList<>();
        @Override public Optional<String> chooseOption(ChoiceRequest r) {
            requests.add(r);
            String pick = r.optionsWithPoints().keySet().iterator().next();
            taken.add(pick);
            return Optional.of(pick);
        }
    }

    @Test
    void req10e_atMostOneActivityPerRoundAndEachActivityAtMostOncePerGame() {
        List<PlayerId> two = ids(2);
        ActivityTaker a = new ActivityTaker();
        Map<PlayerId, PlayerController> m = new LinkedHashMap<>();
        m.put(two.get(0), a);
        m.put(two.get(1), new BotController(new Random(2)));
        engine(new LeftOnlyPassing(), new RandomShuffler(new Random(8)), true, new ArrayList<>()).play(two, m);

        assertTrue(a.requests.size() >= 1 && a.requests.size() <= 4, "asked at most once per round");
        assertEquals(a.taken.size(), new HashSet<>(a.taken).size(), "no activity scored twice: " + a.taken);
        Set<String> already = new HashSet<>();
        for (int i = 0; i < a.requests.size(); i++) {
            for (String offered : a.requests.get(i).optionsWithPoints().keySet()) {
                assertFalse(already.contains(offered), offered + " offered after being scored");
            }
            already.add(a.taken.get(i));
        }
    }

    @Test
    void req10e_choosingAnOptionThatWasNotOfferedIsRejected() {
        List<PlayerId> two = ids(2);
        PlayerController cheat = new Recorder() {
            @Override public Optional<String> chooseOption(ChoiceRequest r) { return Optional.of("Skydiving"); }
        };
        Map<PlayerId, PlayerController> m = new LinkedHashMap<>();
        m.put(two.get(0), cheat);
        m.put(two.get(1), new BotController(new Random(2)));
        assertThrows(GameRuleException.class,
                () -> engine(new LeftOnlyPassing(), new RandomShuffler(new Random(8)), true, new ArrayList<>()).play(two, m));
    }
}
