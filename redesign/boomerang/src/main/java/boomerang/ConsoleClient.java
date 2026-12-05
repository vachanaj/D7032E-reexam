package boomerang;

import java.util.NoSuchElementException;
import java.util.Scanner;

/** A participant playing in the local terminal (used by the host for its own seat). */
public class ConsoleClient implements IClient {
    private final Scanner in = new Scanner(System.in);

    @Override
    public void sendMessage(String message) { System.out.println(message); }

    @Override
    public String receiveMessage() {
        try {
            return in.nextLine();
        } catch (NoSuchElementException e) {
            throw new NetworkException("Console input was closed", e);
        }
    }
}
