package boomerang.core;

import boomerang.event.GameEvent;
import boomerang.event.GameListener;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import boomerang.exception.GameRuleException;
import boomerang.model.Card;
import boomerang.model.PlayerId;
import boomerang.player.PlayerController;
import boomerang.player.PlayerView;
import boomerang.rules.PassingStrategy;
import boomerang.scoring.RoundContext;

/**
 * One round up to (not including) scoring: Throw selection, the pass-and-draft loop and Catch
 * assignment. Picks within a pass are collected from everyone before any is applied, so the outcome
 * never depends on the order players are asked (requirement 7).
 */
final class Round {
    private final int number;
    private final List<PlayerId> players;
    private final Map<PlayerId, PlayerController> controllers;
    private final PassingStrategy passing;
    private final GameListener listener;

    private Map<PlayerId, List<Card>> hands = new LinkedHashMap<>();
    private final Map<PlayerId, Card> throwCards = new LinkedHashMap<>();
    private final Map<PlayerId, List<Card>> drafted = new LinkedHashMap<>();
    private final Map<PlayerId, Card> catchCards = new LinkedHashMap<>();

    Round(int number, List<PlayerId> players, Map<PlayerId, PlayerController> controllers,
          PassingStrategy passing, GameListener listener) {
        this.number = number;
        this.players = players;
        this.controllers = controllers;
        this.passing = passing;
        this.listener = listener;
    }

    Map<PlayerId, RoundContext> play(Map<PlayerId, List<Card>> dealt) {
        dealt.forEach((p, cards) -> {
            hands.put(p, new ArrayList<>(cards));
            drafted.put(p, new ArrayList<>());
        });
        selectThrowCards();
        draftAndPass();
        assignCatchCards();
        return buildContexts();
    }

    private void selectThrowCards() {
        Map<PlayerId, String> picks = new LinkedHashMap<>();
        for (PlayerId p : players) {
            picks.put(p, controllers.get(p).chooseThrow(viewFor(p)));
        }
        picks.forEach((p, id) -> throwCards.put(p, take(p, id)));
    }

    private void draftAndPass() {
        while (hands.get(players.get(0)).size() > 1) {
            passHands();
            Map<PlayerId, String> picks = new LinkedHashMap<>();
            for (PlayerId p : players) {
                picks.put(p, controllers.get(p).chooseDraft(viewFor(p)));
            }
            picks.forEach((p, id) -> {
                Card card = take(p, id);
                drafted.get(p).add(card);
                listener.onEvent(new GameEvent.CardDrafted(p, card));
            });
        }
    }

    private void passHands() {
        Map<PlayerId, List<Card>> next = new LinkedHashMap<>();
        for (int seat = 0; seat < players.size(); seat++) {
            int to = passing.handRecipient(seat, players.size(), number);
            next.put(players.get(to), hands.get(players.get(seat)));
        }
        hands = next;
    }

    private void assignCatchCards() {
        for (int seat = 0; seat < players.size(); seat++) {
            List<Card> remaining = hands.get(players.get(seat));
            if (remaining.size() != 1) {
                throw new GameRuleException("Expected exactly one card left, found " + remaining.size());
            }
            int to = passing.catchRecipient(seat, players.size(), number);
            catchCards.put(players.get(to), remaining.get(0));
        }
        for (PlayerId p : players) {
            listener.onEvent(new GameEvent.CatchAssigned(p, catchCards.get(p), throwCards.get(p)));
        }
    }

    private Map<PlayerId, RoundContext> buildContexts() {
        Map<PlayerId, List<Card>> allCards = new LinkedHashMap<>();
        for (PlayerId p : players) {
            List<Card> cards = new ArrayList<>();
            cards.add(throwCards.get(p));
            cards.addAll(drafted.get(p));
            cards.add(catchCards.get(p));
            allCards.put(p, cards);
        }
        Map<PlayerId, RoundContext> contexts = new LinkedHashMap<>();
        for (PlayerId p : players) {
            Map<PlayerId, List<Card>> others = new LinkedHashMap<>(allCards);
            others.remove(p);
            contexts.put(p, new RoundContext(p, number, throwCards.get(p), drafted.get(p), catchCards.get(p), others));
        }
        return contexts;
    }

    private PlayerView viewFor(PlayerId self) {
        Map<PlayerId, List<Card>> opponents = new LinkedHashMap<>();
        for (PlayerId other : players) {
            if (!other.equals(self)) {
                opponents.put(other, List.copyOf(drafted.get(other)));
            }
        }
        return new PlayerView(self, number, hands.get(self),
                Optional.ofNullable(throwCards.get(self)), drafted.get(self), opponents);
    }

    private Card take(PlayerId player, String cardId) {
        List<Card> hand = hands.get(player);
        for (int i = 0; i < hand.size(); i++) {
            if (hand.get(i).siteId().equals(cardId)) {
                return hand.remove(i);
            }
        }
        throw new GameRuleException("Card " + cardId + " is not in the hand of " + player);
    }
}
