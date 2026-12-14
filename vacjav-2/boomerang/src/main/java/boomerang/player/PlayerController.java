package boomerang.player;

import java.util.Optional;

import boomerang.event.GameEvent;

/**
 * How the engine obtains decisions. Implemented by bots, the console and (later) a network adapter.
 * Card ids are site ids. Implementations must return ids that are in the given view's hand.
 */
public interface PlayerController {
    String chooseThrow(PlayerView view);

    String chooseDraft(PlayerView view);

    /** @return the chosen option, or empty to score nothing in this category this round */
    Optional<String> chooseOption(ChoiceRequest request);

    /** Called for every public game event. Default: ignore. */
    default void notify(GameEvent event) { }
}
