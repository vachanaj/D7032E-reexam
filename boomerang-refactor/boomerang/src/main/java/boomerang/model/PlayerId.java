package boomerang.model;

import java.util.Objects;

/** Identifies a player (human, bot or remote) for the whole game. */
public record PlayerId(String value) {
    public PlayerId {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("PlayerId must not be blank");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
