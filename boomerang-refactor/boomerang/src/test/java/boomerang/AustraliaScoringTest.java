package boomerang;

import static boomerang.TestCards.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import boomerang.edition.australia.AustraliaEdition;
import boomerang.model.Card;
import boomerang.model.PlayerId;
import boomerang.model.PlayerSheet;
import boomerang.model.Region;
import boomerang.model.SymbolCategory;
import boomerang.scoring.CountTableRule;
import boomerang.scoring.PairRule;
import boomerang.scoring.RegionBonus;
import boomerang.scoring.RoundContext;
import boomerang.scoring.RoundScorer;
import boomerang.scoring.SitesRule;
import boomerang.scoring.ThresholdDoubleRule;
import boomerang.scoring.ThrowCatchAbsDiffRule;
import boomerang.scoring.ThrowCatchTieBreaker;

/** Requirement 10 (scoring) and 12 (winner), using the examples printed in the rulebook. */
class AustraliaScoringTest {
    private final PlayerSheet sheet = new PlayerSheet(new PlayerId("P1"));

    private RoundContext withThrowCatch(int t, int c) {
        return context(List.of(numbered("a", t), numbered("b", 1), numbered("c", 1), numbered("d", 1),
                numbered("e", 1), numbered("f", 1), numbered("g", c)));
    }

    // ---- 10a ----
    @Test
    void req10a_throwAndCatchIsAbsoluteDifference() {
        var rule = new ThrowCatchAbsDiffRule();
        assertEquals(3, rule.score(withThrowCatch(4, 1), sheet)); // rulebook: 4 - 1
        assertEquals(3, rule.score(withThrowCatch(1, 4), sheet)); // rulebook: and 1 vs 4
        assertEquals(0, rule.score(withThrowCatch(5, 5), sheet));
    }

    // ---- 10b ----
    @Test
    void req10b_sitesScoreOnePointEachAndNeverTwice() {
        var rule = new SitesRule(1);
        RoundContext ctx = context(List.of(numbered("A", 1), numbered("B", 1), numbered("C", 1),
                numbered("D", 1), numbered("E", 1), numbered("F", 1), numbered("G", 1)));
        assertEquals(7, rule.score(ctx, sheet));
        ctx.roundCards().forEach(c -> sheet.markVisited(c.siteId()));
        assertEquals(0, rule.score(ctx, sheet));
    }

    private Map<PlayerId, PlayerSheet> twoSheets(PlayerId a, PlayerId b) {
        Map<PlayerId, PlayerSheet> m = new LinkedHashMap<>();
        m.put(a, new PlayerSheet(a));
        m.put(b, new PlayerSheet(b));
        return m;
    }

    @Test
    void req10b_regionBonusSharedWhenCompletedSimultaneously() {
        List<Region> regions = List.of(new Region("West", List.of("A", "B", "C", "D")));
        var bonus = new RegionBonus(regions, 3);
        PlayerId p1 = new PlayerId("P1"), p2 = new PlayerId("P2");
        var sheets = twoSheets(p1, p2);
        List.of("A", "B", "C", "D").forEach(s -> { sheets.get(p1).markVisited(s); sheets.get(p2).markVisited(s); });

        Map<PlayerId, Integer> awards = bonus.award(sheets);
        assertEquals(3, awards.get(p1));
        assertEquals(3, awards.get(p2));
    }

    @Test
    void req10b_regionBonusOnlyForTheFirstRoundOfCompletion() {
        List<Region> regions = List.of(new Region("West", List.of("A", "B", "C", "D")));
        var bonus = new RegionBonus(regions, 3);
        PlayerId p1 = new PlayerId("P1"), p2 = new PlayerId("P2");
        var sheets = twoSheets(p1, p2);

        List.of("A", "B", "C", "D").forEach(s -> sheets.get(p1).markVisited(s));
        assertEquals(Map.of(p1, 3), bonus.award(sheets));

        List.of("A", "B", "C", "D").forEach(s -> sheets.get(p2).markVisited(s));
        assertTrue(bonus.award(sheets).isEmpty(), "second player to finish later gets nothing");
        assertTrue(bonus.award(sheets).isEmpty(), "and nobody is paid twice");
    }

    @Test
    void req10b_regionNeedsAllFourSitesAndLastCardCounts() {
        // Regression for the original bug: the Catch card (7th card) must count toward a region.
        var regions = new AustraliaEdition().regions();
        var scorer = new RoundScorer(List.of(), List.of(new RegionBonus(regions, 3)));
        PlayerId p1 = new PlayerId("P1");
        var sheets = twoSheets(p1, new PlayerId("P2"));
        RoundContext c1 = new RoundContext(p1, 1, numbered("A", 1),
                List.of(numbered("B", 1), numbered("C", 1), numbered("x1", 1), numbered("x2", 1), numbered("x3", 1)),
                numbered("D", 1), Map.of()); // D arrives as the Catch card
        var result = scorer.score(Map.of(p1, c1), Map.of(p1, sheets.get(p1)), Map.of());
        assertEquals(3, result.get(p1).get(RegionBonus.NAME));
    }

    // ---- 10c ----
    @Test
    void req10c_collectionsDoubledUpToSeven_rulebookExamples() {
        var rule = new ThresholdDoubleRule("Collections", SymbolCategory.GREEN, 7);
        // Scott: 3 Leaves + 1 Shells = 3 + 3 = 6 -> 12
        RoundContext scott = padded(green("a", "Leaves", 1), green("b", "Leaves", 1),
                green("c", "Leaves", 1), green("d", "Shells", 3));
        assertEquals(12, rule.score(scott, sheet));
        // Rachel: 2 Wildflowers + 1 Souvenirs = 4 + 5 = 9 -> not doubled
        RoundContext rachel = padded(green("a", "Wildflowers", 2), green("b", "Wildflowers", 2),
                green("c", "Souvenirs", 5));
        assertEquals(9, rule.score(rachel, sheet));
    }

    @Test
    void req10c_boundaryAtSevenAndEight() {
        var rule = new ThresholdDoubleRule("Collections", SymbolCategory.GREEN, 7);
        assertEquals(14, rule.score(padded(green("a", "Souvenirs", 5), green("b", "Wildflowers", 2)), sheet)); // 7 -> 14
        assertEquals(8, rule.score(padded(green("a", "Souvenirs", 5), green("b", "Shells", 3)), sheet));       // 8 -> 8
        assertEquals(0, rule.score(padded(), sheet));
    }

    // ---- 10d ----
    @Test
    void req10d_animalPairsScoreOncePerPair() {
        var rule = new PairRule("Animals", SymbolCategory.YELLOW);
        assertEquals(0, rule.score(padded(animal("a", "Kangaroos", 3)), sheet));
        assertEquals(3, rule.score(padded(animal("a", "Kangaroos", 3), animal("b", "Kangaroos", 3)), sheet));
        // rulebook: three of a kind scores as one pair, four of a kind as two
        assertEquals(3, rule.score(padded(animal("a", "Kangaroos", 3), animal("b", "Kangaroos", 3),
                animal("c", "Kangaroos", 3)), sheet));
        assertEquals(6, rule.score(padded(animal("a", "Kangaroos", 3), animal("b", "Kangaroos", 3),
                animal("c", "Kangaroos", 3), animal("d", "Kangaroos", 3)), sheet));
    }

    @Test
    void req10d_differentAnimalsAddUp() {
        var rule = new PairRule("Animals", SymbolCategory.YELLOW);
        // rulebook: pair of koalas (7) + pair of kangaroos (3) = 10
        assertEquals(10, rule.score(padded(animal("a", "Koalas", 7), animal("b", "Koalas", 7),
                animal("c", "Kangaroos", 3), animal("d", "Kangaroos", 3)), sheet));
    }

    // ---- 10e ----
    private static final int[] TABLE = {0, 0, 2, 4, 7, 10, 15};

    private RoundContext activities(String name, int n) {
        Card[] cards = new Card[n];
        for (int i = 0; i < n; i++) cards[i] = activity("x" + i, name);
        return padded(cards);
    }

    @Test
    void req10e_activityTableMatchesScoreSheet() {
        var rule = new CountTableRule("Activities", SymbolCategory.BLUE, TABLE);
        int[] expected = {0, 2, 4, 7, 10, 15}; // for 1..6 icons
        for (int n = 1; n <= 6; n++) {
            assertEquals(expected[n - 1], rule.options(activities("Swimming", n), sheet).get("Swimming"),
                    n + " icons");
        }
    }

    @Test
    void req10e_activityScoredEarlierIsNoLongerOffered() {
        var rule = new CountTableRule("Activities", SymbolCategory.BLUE, TABLE);
        sheet.markChoiceUsed("Activities", "Swimming");
        assertTrue(rule.options(activities("Swimming", 3), sheet).isEmpty());
        assertEquals(4, rule.options(activities("Bushwalking", 3), sheet).get("Bushwalking"));
    }

    @Test
    void req10e_sevenIconsDoNotOverflowTheTable() {
        var rule = new CountTableRule("Activities", SymbolCategory.BLUE, TABLE);
        assertEquals(15, rule.options(activities("Swimming", 7), sheet).get("Swimming"));
    }

    // ---- 12 ----
    @Test
    void req12_tieBrokenByThrowAndCatchPoints() {
        PlayerSheet a = new PlayerSheet(new PlayerId("A")), b = new PlayerSheet(new PlayerId("B"));
        a.addPoints(ThrowCatchAbsDiffRule.NAME, 8);
        b.addPoints(ThrowCatchAbsDiffRule.NAME, 14);
        var tb = new ThrowCatchTieBreaker();
        assertTrue(tb.compare(b, a) > 0);
        assertTrue(tb.compare(a, b) < 0);
    }

    @Test
    void req12_rankingPrefersHigherTotalThenThrowAndCatch() {
        PlayerId a = new PlayerId("A"), b = new PlayerId("B"), c = new PlayerId("C");
        Map<PlayerId, PlayerSheet> sheets = new LinkedHashMap<>();
        for (PlayerId id : List.of(a, b, c)) sheets.put(id, new PlayerSheet(id));
        sheets.get(a).addPoints("Other", 40);  sheets.get(a).addPoints(ThrowCatchAbsDiffRule.NAME, 10); // 50, T&C 10
        sheets.get(b).addPoints("Other", 30);  sheets.get(b).addPoints(ThrowCatchAbsDiffRule.NAME, 20); // 50, T&C 20
        sheets.get(c).addPoints("Other", 49);                                                           // 49

        var standings = boomerang.core.Ranking.rank(List.of(a, b, c), sheets, new ThrowCatchTieBreaker());
        assertEquals(List.of(b), standings.winners(), "equal totals: most Throw & Catch wins");
        assertEquals(Map.of(a, 50, b, 50, c, 49), standings.totals());
    }

    @Test
    void req12_playersTiedOnEverythingAreAllWinners() {
        PlayerId a = new PlayerId("A"), b = new PlayerId("B");
        Map<PlayerId, PlayerSheet> sheets = new LinkedHashMap<>();
        for (PlayerId id : List.of(a, b)) { sheets.put(id, new PlayerSheet(id)); sheets.get(id).addPoints("X", 5); }
        assertEquals(List.of(a, b), boomerang.core.Ranking.rank(List.of(a, b), sheets, new ThrowCatchTieBreaker()).winners());
    }
}
