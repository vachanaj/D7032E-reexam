package boomerang.model;

import java.util.Objects;

/** A named symbol with an edition-defined point value (e.g. "Shells", 3). */
public record Symbol(String name, int value) {
    public Symbol {
        Objects.requireNonNull(name, "name");
    }
}
