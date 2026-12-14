package boomerang.network;

import boomerang.player.ChoiceRequest;
import boomerang.player.PlayerView;

/** The typed protocol between server and client. The wire format lives only in {@link MessageCodec}. */
public sealed interface Message {
    record Welcome(String playerId, String edition) implements Message { }

    /** A public game event, already rendered as text. */
    record Text(String text) implements Message { }

    record PromptThrow(PlayerView view) implements Message { }

    record PromptDraft(PlayerView view) implements Message { }

    record PromptChoice(ChoiceRequest request) implements Message { }

    /** Reply to any prompt: a card id, an option name, or "" for "none". */
    record Answer(String value) implements Message { }

    record GameOver(String text) implements Message { }
}
