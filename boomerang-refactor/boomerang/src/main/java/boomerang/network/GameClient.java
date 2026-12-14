package boomerang.network;

import java.util.function.Consumer;

import boomerang.player.PlayerController;

/**
 * Client side of the protocol. It owns no game logic: every prompt is delegated to a
 * {@link PlayerController}, so the same client works for a human (console) or a bot.
 */
public final class GameClient {
    private final Transport transport;
    private final PlayerController controller;
    private final Consumer<String> output;

    public GameClient(Transport transport, PlayerController controller, Consumer<String> output) {
        this.transport = transport;
        this.controller = controller;
        this.output = output;
    }

    /** Plays until the server announces the end of the game. */
    public void run() {
        while (true) {
            Message m = transport.receive();
            switch (m) {
                case Message.Welcome w -> output.accept("Connected as " + w.playerId() + " | " + w.edition());
                case Message.Text t -> output.accept(t.text());
                case Message.PromptThrow p -> transport.send(new Message.Answer(controller.chooseThrow(p.view())));
                case Message.PromptDraft p -> transport.send(new Message.Answer(controller.chooseDraft(p.view())));
                case Message.PromptChoice p ->
                        transport.send(new Message.Answer(controller.chooseOption(p.request()).orElse("")));
                case Message.GameOver g -> {
                    output.accept(g.text());
                    return;
                }
                case Message.Answer a -> throw new NetworkException("Unexpected ANSWER from server");
            }
        }
    }
}
