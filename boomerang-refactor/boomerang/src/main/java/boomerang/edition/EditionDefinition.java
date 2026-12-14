package boomerang.edition;

import java.util.List;

import boomerang.model.Card;
import boomerang.model.Region;
import boomerang.scoring.ChoiceScoringRule;
import boomerang.scoring.GameBonus;
import boomerang.scoring.ScoringRule;
import boomerang.scoring.TieBreaker;

/**
 * Everything that differs between Boomerang editions. The engine depends only on this interface,
 * so adding Europe or USA means adding one implementation and no engine changes.
 */
public interface EditionDefinition {
    String name();

    /** The full deck (28 cards in every edition). */
    List<Card> cards();

    List<Region> regions();

    List<ScoringRule> roundRules();

    List<ChoiceScoringRule> choiceRules();

    List<GameBonus> bonuses();

    TieBreaker tieBreaker();
}
