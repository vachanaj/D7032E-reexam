package boomerang.network;

import java.util.Optional;

import boomerang.event.GameEvent;
import boomerang.player.ChoiceRequest;
import boomerang.player.PlayerController;
import boomerang.player.PlayerView;
import boomerang.ui.EventFormatter;

/** Adapter: lets the engine treat a remote client as just another {@link PlayerController}. */
public final class RemoteController implements PlayerController {
    private final Transport transport;

    public RemoteController(Transport transport) {
        this.transport = transport;
    }

    @Override
    public String chooseThrow(PlayerView view) {
        transport.send(new Message.PromptThrow(view));
        return expectAnswer();
    }

    @Override
    public String chooseDraft(PlayerView view) {
        transport.send(new Message.PromptDraft(view));
        return expectAnswer();
    }

    @Override
    public Optional<String> chooseOption(ChoiceRequest request) {
        transport.send(new Message.PromptChoice(request));
        String answer = expectAnswer();
        return answer.isBlank() ? Optional.empty() : Optional.of(answer);
    }

    @Override
    public void notify(GameEvent event) {
        String text = EventFormatter.format(event);
        transport.send(event instanceof GameEvent.GameEnded ? new Message.GameOver(text) : new Message.Text(text));
    }

    private String expectAnswer() {
        Message m = transport.receive();
        if (m instanceof Message.Answer a) {
            return a.value();
        }
        throw new NetworkException("Expected ANSWER but got " + m.getClass().getSimpleName());
    }
}
