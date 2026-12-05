package boomerang;

import java.util.Objects;

/** One immutable tourist-site card. A symbol the card does not have is the empty string. */
public final class Card {
    public final String name;
    public final String letter;
    public final String region;
    public final int number;
    public final String collections;
    public final String animals;
    public final String activities;

    public Card(String name, String letter, String region, int number,
                String collections, String animals, String activities) {
        this.name = Objects.requireNonNull(name);
        this.letter = Objects.requireNonNull(letter);
        this.region = Objects.requireNonNull(region);
        this.number = number;
        this.collections = Objects.requireNonNull(collections);
        this.animals = Objects.requireNonNull(animals);
        this.activities = Objects.requireNonNull(activities);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Card)) return false;
        Card other = (Card) o;
        return letter.equals(other.letter) && name.equals(other.name);
    }

    @Override
    public int hashCode() { return Objects.hash(letter, name); }

    @Override
    public String toString() { return name + " [" + letter + "]"; }
}
