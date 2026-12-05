package boomerang;

import java.util.Random;

/**
 * A computer-controlled participant. It reads the prompt that was sent last
 * (see {@link IClient#OPTIONS_PREFIX} and {@link IClient#YES_NO_HINT}) and answers it:
 * a random legal card for draft prompts, "Y" for yes/no prompts.
 */
public class BotClient implements IClient {
    private final Random random;
    private volatile String lastMessage = "";

    public BotClient() { this(new Random()); }
    public BotClient(Random random) { this.random = random; }

    @Override
    public void sendMessage(String message) { lastMessage = message; }

    @Override
    public String receiveMessage() {
        String prompt = lastMessage;
        int start = prompt.indexOf(OPTIONS_PREFIX);
        if (start >= 0) {
            int end = prompt.lastIndexOf(']');
            String[] letters = prompt.substring(start + OPTIONS_PREFIX.length(), end).split(", ");
            return letters[random.nextInt(letters.length)];
        }
        if (prompt.contains(YES_NO_HINT)) return "Y";
        throw new IllegalStateException("Bot does not understand prompt: " + prompt);
    }
}
