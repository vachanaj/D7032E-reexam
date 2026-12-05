package boomerang;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/** Test double for IClient: records everything sent, answers from a script, then falls back to a bot. */
class MockClient implements IClient {
    final List<String> sent = new CopyOnWriteArrayList<>();
    private final Deque<String> script = new ArrayDeque<>();
    private final BotClient autopilot;
    private Runnable beforeReply = () -> { };
    int inputsRequested = 0;

    /** Script-only client: asking for more input than scripted is a test failure. */
    static MockClient scripted(String... answers) {
        MockClient m = new MockClient(null);
        m.script.addAll(Arrays.asList(answers));
        return m;
    }

    /** Client that plays by itself (random legal cards, always "Y"). */
    static MockClient autopilot(long seed) { return new MockClient(new BotClient(new Random(seed))); }

    private MockClient(BotClient autopilot) { this.autopilot = autopilot; }

    MockClient beforeReply(Runnable hook) { this.beforeReply = hook; return this; }

    @Override
    public void sendMessage(String message) {
        sent.add(message);
        if (autopilot != null) autopilot.sendMessage(message);
    }

    @Override
    public String receiveMessage() {
        inputsRequested++;
        beforeReply.run();
        if (!script.isEmpty()) return script.poll();
        if (autopilot != null) return autopilot.receiveMessage();
        throw new IllegalStateException("No scripted input left");
    }
}
