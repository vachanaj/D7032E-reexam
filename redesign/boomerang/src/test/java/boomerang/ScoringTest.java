package boomerang;

import static boomerang.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

/** Requirement 5a and 10 (a-e) plus the tie-break of requirement 12a. */
class ScoringTest {

    // ---------------------------------------------------------------- 5a / 10a Throw & Catch
    @Test void req10a_throwAndCatchIsTheAbsoluteDifference() {
        BoomerangAustralia g = newGame(2, 1);
        assertEquals(5, BoomerangAustralia.throwCatchScore(cards(g, "A B C E F H I")));   // 1 vs 6
        assertEquals(5, BoomerangAustralia.throwCatchScore(cards(g, "I B C E F H A")));   // 6 vs 1: never negative
        assertEquals(0, BoomerangAustralia.throwCatchScore(cards(g, "A B C E F H D")));   // 1 vs 1
        assertEquals(6, BoomerangAustralia.throwCatchScore(cards(g, "A B C E F H Y")));   // 1 vs 7
    }

    // ---------------------------------------------------------------- 10c Collections
    @Test void req10c_totalOfOneToSevenIsDoubled() {
        BoomerangAustralia g = newGame(2, 1);
        // Leaves 1 + Shells 3 + Wildflowers 2 = 6 -> 12
        assertEquals(12, BoomerangAustralia.collectionsScore(cards(g, "A B C D E F H")));
        // Souvenirs 5 + Wildflowers 2 = 7 -> 14 (7 is still doubled)
        assertEquals(14, BoomerangAustralia.collectionsScore(cards(g, "K D B E F H J")));
    }

    @Test void req10c_totalAboveSevenIsNotDoubled() {
        BoomerangAustralia g = newGame(2, 1);
        // Souvenirs 5 + Wildflowers 2 + Wildflowers 2 = 9
        assertEquals(9, BoomerangAustralia.collectionsScore(cards(g, "K I L B E F H")));
        // Souvenirs 5 + Shells 3 = 8
        assertEquals(8, BoomerangAustralia.collectionsScore(cards(g, "K C E F H N Q")));
    }

    @Test void req10c_noCollectionsScoresZero() {
        assertEquals(0, BoomerangAustralia.collectionsScore(cards(newGame(2, 1), "B E F H J M N")));
    }

    // ---------------------------------------------------------------- 10d Animals
    @Test void req10d_aSinglePairScoresTheAnimalValue() {
        BoomerangAustralia g = newGame(2, 1);
        assertEquals(3, BoomerangAustralia.animalsScore(cards(g, "B C A D E F H")));   // 2 kangaroos
        assertEquals(7, BoomerangAustralia.animalsScore(cards(g, "M H A B E F D")));   // 2 koalas
    }

    @Test void req10d_severalPairsAreAllScored() {
        BoomerangAustralia g = newGame(2, 1);
        assertEquals(7, BoomerangAustralia.animalsScore(cards(g, "B C E N A D G")));   // kangaroos 3 + emus 4
        assertEquals(8, BoomerangAustralia.animalsScore(cards(g, "E N R T A D G")));   // 4 emus = 2 pairs
    }

    @Test void req10d_unpairedAnimalsScoreNothingAndOddCardsDoNotCountAsPairs() {
        BoomerangAustralia g = newGame(2, 1);
        assertEquals(0, BoomerangAustralia.animalsScore(cards(g, "A D I K L P V")));
        assertEquals(3, BoomerangAustralia.animalsScore(cards(g, "B C J A D E F")));   // 3 kangaroos = 1 pair
    }

    // ---------------------------------------------------------------- 10e Activities
    @Test void req10e_activityScoreTable() {
        int[] expected = {0, 0, 2, 4, 7, 10, 15};
        for (int count = 0; count <= 6; count++)
            assertEquals(expected[count], BoomerangAustralia.activityPoints(count), "count " + count);
    }

    @Test void req10e_countsOnlyTheRequestedActivity() {
        assertEquals(3, BoomerangAustralia.countActivity(cards(newGame(2, 1), "D K M B C E H"), "Bushwalking"));
    }

    @Test void req10e_i_onlyOneActivityPerRound() {
        BoomerangAustralia g = newGame(List.of(MockClient.scripted("Y"), MockClient.autopilot(1)));
        Player p = g.getPlayers().get(0);
        setDraft(g, p, "D K M B C E H");
        g.calculateRoundScore(p);
        assertEquals(1, clientOf(g, 0).inputsRequested, "after the first accepted activity no more questions are asked");
        assertEquals(1, p.getScoreSheet().getActivitiesScore().size());
    }

    @Test void req10e_ii_eachActivityOnlyOncePerGame() {
        // Round 1: decline Indigenous Culture, take Bushwalking. Round 2: Bushwalking must not be offered again.
        MockClient client = MockClient.scripted("N", "Y", "Y");
        BoomerangAustralia g = newGame(List.of(client, MockClient.autopilot(1)));
        Player p = g.getPlayers().get(0);
        setDraft(g, p, "D K M B C E H");
        g.calculateRoundScore(p);
        assertEquals(Map.of("Bushwalking", 4), p.getScoreSheet().getActivitiesScore());

        int before = client.sent.size();
        setDraft(g, p, "D K M B C E H");
        g.calculateRoundScore(p);
        List<String> round2 = client.sent.subList(before, client.sent.size());
        assertTrue(round2.stream().noneMatch(m -> m.contains("Bushwalking (")), "Bushwalking was offered twice");
        assertEquals(2, p.getScoreSheet().getActivitiesScore().size());
        assertThrows(IllegalStateException.class, () -> p.getScoreSheet().recordActivityScore("Bushwalking", 1));
    }

    @Test void req10e_scoringAnActivityIsOptional() {
        MockClient client = MockClient.scripted("N", "N", "N", "N");
        BoomerangAustralia g = newGame(List.of(client, MockClient.autopilot(1)));
        Player p = g.getPlayers().get(0);
        setDraft(g, p, "D K M B C E H");
        g.calculateRoundScore(p);
        assertEquals(0, p.getScoreSheet().getActivitiesTotal());
        assertTrue(p.getScoreSheet().getActivitiesScore().isEmpty());
    }

    @Test void req10e_invalidYesNoAnswersAreAskedAgain() {
        MockClient client = MockClient.scripted("maybe", "Y");
        BoomerangAustralia g = newGame(List.of(client, MockClient.autopilot(1)));
        Player p = g.getPlayers().get(0);
        setDraft(g, p, "D K M B C E H");
        g.calculateRoundScore(p);
        assertEquals(2, client.inputsRequested);
        assertEquals(1, p.getScoreSheet().getActivitiesScore().size());
    }

    // ---------------------------------------------------------------- 10 (all categories together)
    @Test void req10_wholeRoundScoreIsTheSumOfAllCategories() {
        // Draft D K M B C E H:  Throw D=1, Catch H=4 -> 3 | 7 new sites | collections 2+5+3 = 10 (>7, not doubled)
        // animals: kangaroos B,C = 3 and koalas M,H = 7 -> 10 | Indigenous Culture declined, Bushwalking (3 cards) = 4
        MockClient client = MockClient.scripted("N", "Y");
        BoomerangAustralia g = newGame(List.of(client, MockClient.autopilot(1)));
        Player p = g.getPlayers().get(0);
        setDraft(g, p, "D K M B C E H");
        int points = g.calculateRoundScore(p);
        assertEquals(3 + 7 + 10 + 10 + 4, points);
        ScoreSheet s = p.getScoreSheet();
        assertEquals(3, s.getThrowCatchScore());
        assertEquals(7, s.getSitesScore());
        assertEquals(10, s.getCollectionsScore());
        assertEquals(10, s.getAnimalsScore());
        assertEquals(4, s.getActivitiesTotal());
        assertEquals(34, s.getTotalScore());
    }

    @Test void req10_scoringAnUnfinishedDraftIsRejected() {
        BoomerangAustralia g = newGame(2, 1);
        Player p = g.getPlayers().get(0);
        p.addToHand(card(g, "A"));
        p.addCardToDraft(card(g, "A"));
        assertThrows(IllegalStateException.class, () -> g.calculateRoundScore(p));
    }

    // ---------------------------------------------------------------- 10b Tourist sites
    @Test void req10b_eachNewSiteScoresOnePointAndNeverAgain() {
        BoomerangAustralia g = newGame(List.of(MockClient.scripted("N", "N", "N", "N", "N", "N", "N", "N"), MockClient.autopilot(1)));
        Player p = g.getPlayers().get(0);
        setDraft(g, p, "A B C D E F G");
        g.calculateRoundScore(p);
        assertEquals(7, p.getScoreSheet().getSitesScore());
        setDraft(g, p, "A B C H I J K");          // A, B, C already visited -> only H, I, J, K are new
        g.calculateRoundScore(p);
        assertEquals(11, p.getScoreSheet().getSitesScore());
    }

    @Test void req10b_i_firstPlayerToCompleteARegionGetsThreeBonusPoints() {
        BoomerangAustralia g = newGame(2, 1);
        setDraft(g, g.getPlayers().get(0), "A B C D E F G");   // Western Australia complete
        setDraft(g, g.getPlayers().get(1), "H I M N Q R U");   // nothing complete
        g.awardRoundBonuses();
        assertEquals(3, g.getPlayers().get(0).getScoreSheet().getRegionBonus());
        assertEquals(0, g.getPlayers().get(1).getScoreSheet().getRegionBonus());
        assertTrue(g.getClaimedRegions().contains("Western Australia"));
    }

    @Test void req10b_ii_playersCompletingTheSameRegionInTheSameRoundAllGetTheBonus() {
        BoomerangAustralia g = newGame(2, 1);
        setDraft(g, g.getPlayers().get(0), "A B C D E F G");
        setDraft(g, g.getPlayers().get(1), "D C B A H I M");
        g.awardRoundBonuses();
        assertEquals(3, g.getPlayers().get(0).getScoreSheet().getRegionBonus());
        assertEquals(3, g.getPlayers().get(1).getScoreSheet().getRegionBonus());
    }

    @Test void req10b_aRegionCompletedLaterByAnotherPlayerGivesNoBonus() {
        BoomerangAustralia g = newGame(2, 1);
        setDraft(g, g.getPlayers().get(0), "A B C D E F G");
        setDraft(g, g.getPlayers().get(1), "H I M N Q R U");
        g.awardRoundBonuses();                                   // player 0 claims Western Australia
        setDraft(g, g.getPlayers().get(1), "A B C D N Q R");     // player 1 completes it in a later round
        g.awardRoundBonuses();
        assertEquals(0, g.getPlayers().get(1).getScoreSheet().getRegionBonus());
        assertEquals(3, g.getPlayers().get(0).getScoreSheet().getRegionBonus(), "not awarded twice");
    }

    @Test void req10b_sitesFromEarlierRoundsCountTowardsCompletingARegion() {
        BoomerangAustralia g = newGame(2, 1);
        Player p0 = g.getPlayers().get(0);
        p0.getScoreSheet().markSitesVisited(cards(g, "A B"));     // visited in an earlier round
        setDraft(g, p0, "C D E F H I M");                         // adds C and D this round
        setDraft(g, g.getPlayers().get(1), "N Q R U V W X");
        g.awardRoundBonuses();
        assertEquals(3, p0.getScoreSheet().getRegionBonus());
    }

    // ---------------------------------------------------------------- 12 Game end
    @Test void req12_highestTotalWins() {
        BoomerangAustralia g = newGame(2, 1);
        g.getPlayers().get(0).getScoreSheet().addCollectionsScore(20);
        g.getPlayers().get(1).getScoreSheet().addCollectionsScore(10);
        assertEquals(List.of(g.getPlayers().get(0)), g.determineWinners());
    }

    @Test void req12a_tieIsBrokenByThrowAndCatchPoints() {
        BoomerangAustralia g = newGame(3, 1);
        ScoreSheet a = g.getPlayers().get(0).getScoreSheet();
        ScoreSheet b = g.getPlayers().get(1).getScoreSheet();
        ScoreSheet c = g.getPlayers().get(2).getScoreSheet();
        a.addThrowCatchScore(3); a.addCollectionsScore(7);   // 10
        b.addThrowCatchScore(6); b.addCollectionsScore(4);   // 10, more Throw & Catch
        c.addCollectionsScore(2);                            // 2
        assertEquals(List.of(g.getPlayers().get(1)), g.determineWinners());
    }

    @Test void req12a_aTieOnBothCriteriaYieldsSeveralWinners() {
        BoomerangAustralia g = newGame(2, 1);
        for (Player p : g.getPlayers()) { p.getScoreSheet().addThrowCatchScore(5); p.getScoreSheet().addAnimalsScore(5); }
        assertEquals(2, g.determineWinners().size());
    }

    @Test void scoreSheetTotalAddsEveryCategory() {
        BoomerangAustralia g = newGame(2, 1);
        ScoreSheet s = new ScoreSheet();
        s.addThrowCatchScore(5);
        s.markSitesVisited(cards(g, "A B C D E F G"));
        s.addCollectionsScore(10);
        s.addAnimalsScore(7);
        s.recordActivityScore("Swimming", 4);
        s.addRegionBonus(3);
        assertEquals(5 + 7 + 10 + 7 + 4 + 3, s.getTotalScore());
    }
}
