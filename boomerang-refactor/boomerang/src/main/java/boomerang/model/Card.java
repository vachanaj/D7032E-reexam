package boomerang.model;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * An edition-agnostic card. The siteId doubles as the card id because every card shows exactly one
 * unique site. Symbols are keyed by their structural role.
 */
public record Card(
        String siteId,
        String siteName,
        String region,
        int throwNumber,
        Map<SymbolCategory, Symbol> symbols) {

    public Card {
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(siteName, "siteName");
        Objects.requireNonNull(region, "region");
        if (throwNumber < 1) {
            throw new IllegalArgumentException("throwNumber must be positive: " + throwNumber);
        }
        symbols = Map.copyOf(symbols);
    }

    public Optional<Symbol> symbol(SymbolCategory category) {
        return Optional.ofNullable(symbols.get(category));
    }
}
