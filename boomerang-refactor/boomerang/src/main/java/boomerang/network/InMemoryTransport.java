package boomerang.network;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/** Two connected in-process endpoints. Lets tests exercise the full protocol without sockets. */
public final class InMemoryTransport implements Transport {
    private final BlockingQueue<Message> inbox;
    private final BlockingQueue<Message> outbox;

    private InMemoryTransport(BlockingQueue<Message> inbox, BlockingQueue<Message> outbox) {
        this.inbox = inbox;
        this.outbox = outbox;
    }

    /** @return {server side, client side} */
    public static InMemoryTransport[] pair() {
        BlockingQueue<Message> a = new LinkedBlockingQueue<>();
        BlockingQueue<Message> b = new LinkedBlockingQueue<>();
        return new InMemoryTransport[] {new InMemoryTransport(a, b), new InMemoryTransport(b, a)};
    }

    @Override
    public void send(Message message) {
        // Round-trip through the codec so tests also cover the wire format.
        outbox.add(MessageCodec.decode(MessageCodec.encode(message)));
    }

    @Override
    public Message receive() {
        try {
            Message m = inbox.poll(10, TimeUnit.SECONDS);
            if (m == null) {
                throw new NetworkException("Timed out waiting for a message");
            }
            return m;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new NetworkException("Interrupted", e);
        }
    }

    @Override
    public void close() { }
}
