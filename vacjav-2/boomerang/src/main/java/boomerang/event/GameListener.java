package boomerang.event;

/** Observer for {@link GameEvent}s (console renderer, logger, network broadcaster, test recorder). */
@FunctionalInterface
public interface GameListener {
    void onEvent(GameEvent event);
}
