package boomerang.core;

import boomerang.event.GameEvent;
import boomerang.event.GameListener;
import boomerang.event.Standings;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import boomerang.edition.EditionDefinition;
import boomerang.exception.GameRuleException;
import boomerang.model.Card;
import boomerang.model.PlayerId;
import boomerang.model.PlayerSheet;
import boomerang.player.ChoiceRequest;
import boomerang.player.PlayerController;
import boomerang.rules.Dealer;
import boomerang.rules.PassingStrategy;
import boomerang.scoring.ChoiceScoringRule;
import boomerang.scoring.RoundContext;
import boomerang.scoring.RoundScorer;

/**
 * Runs a complete game. It knows the round skeleton (deal, throw, draft, catch, choose, score)
 * but nothing about any particular edition, network or user interface.
 */
public final class GameEngine {
    public static final int MIN_PLAYERS = 2;
    public static final int MAX_PLAYERS = 4;
    public static final int ROUNDS = 4;

    private final EditionDefinition edition;
    private final PassingStrategy passing;
    private final Dealer dealer;
    private final GameListener listener;

    public GameEngine(EditionDefinition edition, PassingStrategy passing, Dealer dealer, GameListener listener) {
        this.edition = Objects.requireNonNull(edition, "edition");
        this.passing = Objects.requireNonNull(passing, "passing");
        this.dealer = Objects.requireNonNull(dealer, "dealer");
        this.listener = Objects.requireNonNull(listener, "listener");
    }

    public Standings play(List<PlayerId> players, Map<PlayerId, PlayerController> controllers) {
        validate(players, controllers);
        Map<PlayerId, PlayerSheet> sheets = new LinkedHashMap<>();
        players.forEach(p -> sheets.put(p, new PlayerSheet(p)));
        RoundScorer scorer = new RoundScorer(edition.roundRules(), edition.bonuses());

        List<Card> leftovers = List.of();
        for (int round = 1; round <= ROUNDS; round++) {
            publish(new GameEvent.RoundStarted(round), controllers);
            Dealer.Deal deal = dealer.deal(edition.cards(), players, leftovers);
            leftovers = deal.leftovers();

            Round r = new Round(round, players, controllers, passing, e -> publish(e, controllers));
            Map<PlayerId, RoundContext> contexts = r.play(deal.hands());
            Map<PlayerId, Map<String, Integer>> choices = choicePhase(contexts, sheets, controllers);
            Map<PlayerId, Map<String, Integer>> breakdown = scorer.score(contexts, sheets, choices);
            publish(new GameEvent.RoundScored(round, breakdown), controllers);
        }

        Standings standings = Ranking.rank(players, sheets, edition.tieBreaker());
        publish(new GameEvent.GameEnded(standings), controllers);
        return standings;
    }

    private Map<PlayerId, Map<String, Integer>> choicePhase(
            Map<PlayerId, RoundContext> contexts,
            Map<PlayerId, PlayerSheet> sheets,
            Map<PlayerId, PlayerController> controllers) {

        Map<PlayerId, Map<String, Integer>> result = new LinkedHashMap<>();
        for (Map.Entry<PlayerId, RoundContext> e : contexts.entrySet()) {
            PlayerSheet sheet = sheets.get(e.getKey());
            Map<String, Integer> points = new LinkedHashMap<>();
            for (ChoiceScoringRule rule : edition.choiceRules()) {
                Map<String, Integer> options = rule.options(e.getValue(), sheet);
                if (options.isEmpty()) {
                    continue;
                }
                ChoiceRequest request = new ChoiceRequest(rule.name(), options, e.getValue().roundCards());
                Optional<String> choice = controllers.get(e.getKey()).chooseOption(request);
                if (choice.isPresent()) {
                    String picked = choice.get();
                    if (!options.containsKey(picked)) {
                        throw new GameRuleException(
                                "'" + picked + "' is not a valid " + rule.name() + " option for " + e.getKey());
                    }
                    sheet.markChoiceUsed(rule.name(), picked);
                    points.put(rule.name(), options.get(picked));
                }
            }
            result.put(e.getKey(), points);
        }
        return result;
    }

    private void validate(List<PlayerId> players, Map<PlayerId, PlayerController> controllers) {
        if (players == null || players.size() < MIN_PLAYERS || players.size() > MAX_PLAYERS) {
            throw new IllegalArgumentException("Boomerang is played by 2 to 4 players, got "
                    + (players == null ? 0 : players.size()));
        }
        if (players.stream().distinct().count() != players.size()) {
            throw new IllegalArgumentException("Player ids must be unique");
        }
        for (PlayerId p : players) {
            if (!controllers.containsKey(p)) {
                throw new IllegalArgumentException("No controller for " + p);
            }
        }
    }

    /** Sends the event to the engine listener and to every controller (e.g. remote players). */
    private void publish(GameEvent event, Map<PlayerId, PlayerController> controllers) {
        listener.onEvent(event);
        controllers.values().forEach(c -> c.notify(event));
    }
}
