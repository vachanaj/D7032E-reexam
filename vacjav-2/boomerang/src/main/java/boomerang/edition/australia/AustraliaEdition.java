package boomerang.edition.australia;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import boomerang.edition.EditionDefinition;
import boomerang.model.Card;
import boomerang.model.Region;
import boomerang.model.Symbol;
import boomerang.model.SymbolCategory;
import boomerang.scoring.ChoiceScoringRule;
import boomerang.scoring.CountTableRule;
import boomerang.scoring.GameBonus;
import boomerang.scoring.PairRule;
import boomerang.scoring.RegionBonus;
import boomerang.scoring.ScoringRule;
import boomerang.scoring.SitesRule;
import boomerang.scoring.ThresholdDoubleRule;
import boomerang.scoring.ThrowCatchAbsDiffRule;
import boomerang.scoring.ThrowCatchTieBreaker;
import boomerang.scoring.TieBreaker;

/** Boomerang: Australia. GREEN = Collections, YELLOW = Animals, BLUE = Activities. */
public final class AustraliaEdition implements EditionDefinition {
    public static final String COLLECTIONS = "Collections";
    public static final String ANIMALS = "Animals";
    public static final String ACTIVITIES = "Activities";
    private static final int REGION_BONUS = 3;
    private static final int COLLECTION_DOUBLE_LIMIT = 7;
    /** Index = number of matching icons (0..6). */
    private static final int[] ACTIVITY_TABLE = {0, 0, 2, 4, 7, 10, 15};

    private static final Map<String, Integer> COLLECTION_VALUES =
            Map.of("Leaves", 1, "Wildflowers", 2, "Shells", 3, "Souvenirs", 5);
    private static final Map<String, Integer> ANIMAL_VALUES =
            Map.of("Kangaroos", 3, "Emus", 4, "Wombats", 5, "Koalas", 7, "Platypuses", 9);

    private final List<Card> cards = buildCards();
    private final List<Region> regions = buildRegions();

    @Override public String name() { return "Boomerang Australia"; }

    @Override public List<Card> cards() { return cards; }

    @Override public List<Region> regions() { return regions; }

    @Override
    public List<ScoringRule> roundRules() {
        return List.of(
                new ThrowCatchAbsDiffRule(),
                new SitesRule(1),
                new ThresholdDoubleRule(COLLECTIONS, SymbolCategory.GREEN, COLLECTION_DOUBLE_LIMIT),
                new PairRule(ANIMALS, SymbolCategory.YELLOW));
    }

    @Override
    public List<ChoiceScoringRule> choiceRules() {
        return List.of(new CountTableRule(ACTIVITIES, SymbolCategory.BLUE, ACTIVITY_TABLE));
    }

    @Override
    public List<GameBonus> bonuses() {
        return List.of(new RegionBonus(regions, REGION_BONUS));
    }

    @Override
    public TieBreaker tieBreaker() { return new ThrowCatchTieBreaker(); }

    // ---- data -------------------------------------------------------------------------------

    private static List<Region> buildRegions() {
        return List.of(
                new Region("Western Australia", List.of("A", "B", "C", "D")),
                new Region("Northern Territory", List.of("E", "F", "G", "H")),
                new Region("Queensland", List.of("I", "J", "K", "L")),
                new Region("South Australia", List.of("M", "N", "O", "P")),
                new Region("New South Wales", List.of("Q", "R", "S", "T")),
                new Region("Victoria", List.of("U", "V", "W", "X")),
                new Region("Tasmania", List.of("Y", "Z", "*", "-")));
    }

    private static List<Card> buildCards() {
        String wa = "Western Australia", nt = "Northern Territory", qld = "Queensland",
                sa = "South Australia", nsw = "New South Wales", vic = "Victoria", tas = "Tasmania";
        List<Card> deck = new ArrayList<>();
        //                  letter name                         region number collection    animal       activity
        deck.add(card("A", "The Bungle Bungles",          wa,  1, "Leaves",      null,         "Indigenous Culture"));
        deck.add(card("B", "The Pinnacles",               wa,  1, null,          "Kangaroos",  "Sightseeing"));
        deck.add(card("C", "Margaret River",              wa,  1, "Shells",      "Kangaroos",  null));
        deck.add(card("D", "Kalbarri National Park",      wa,  1, "Wildflowers", null,         "Bushwalking"));
        deck.add(card("E", "Uluru",                       nt,  4, null,          "Emus",       "Indigenous Culture"));
        deck.add(card("F", "Kakadu National Park",        nt,  4, null,          "Wombats",    "Sightseeing"));
        deck.add(card("G", "Nitmiluk National Park",      nt,  4, "Shells",      "Platypuses", null));
        deck.add(card("H", "King's Canyon",               nt,  4, null,          "Koalas",     "Swimming"));
        deck.add(card("I", "The Great Barrier Reef",      qld, 6, "Wildflowers", null,         "Sightseeing"));
        deck.add(card("J", "The Whitsundays",             qld, 6, null,          "Kangaroos",  "Indigenous Culture"));
        deck.add(card("K", "Daintree Rainforest",         qld, 6, "Souvenirs",   null,         "Bushwalking"));
        deck.add(card("L", "Surfers Paradise",            qld, 6, "Wildflowers", null,         "Swimming"));
        deck.add(card("M", "Barossa Valley",              sa,  3, null,          "Koalas",     "Bushwalking"));
        deck.add(card("N", "Lake Eyre",                   sa,  3, null,          "Emus",       "Swimming"));
        deck.add(card("O", "Kangaroo Island",             sa,  3, null,          "Kangaroos",  "Bushwalking"));
        deck.add(card("P", "Mount Gambier",               sa,  3, "Wildflowers", null,         "Sightseeing"));
        deck.add(card("Q", "Blue Mountains",              nsw, 5, null,          "Wombats",    "Indigenous Culture"));
        deck.add(card("R", "Sydney Harbour",              nsw, 5, null,          "Emus",       "Sightseeing"));
        deck.add(card("S", "Bondi Beach",                 nsw, 5, null,          "Wombats",    "Swimming"));
        deck.add(card("T", "Hunter Valley",               nsw, 5, null,          "Emus",       "Bushwalking"));
        deck.add(card("U", "Melbourne",                   vic, 2, null,          "Wombats",    "Bushwalking"));
        deck.add(card("V", "The MCG",                     vic, 2, "Leaves",      null,         "Indigenous Culture"));
        deck.add(card("W", "Twelve Apostles",             vic, 2, "Shells",      null,         "Swimming"));
        deck.add(card("X", "Royal Exhibition Building",   vic, 2, "Leaves",      "Platypuses", null));
        deck.add(card("Y", "Salamanca Markets",           tas, 7, "Leaves",      "Emus",       null));
        deck.add(card("Z", "Mount Wellington",            tas, 7, null,          "Koalas",     "Sightseeing"));
        deck.add(card("*", "Port Arthur",                 tas, 7, "Leaves",      null,         "Indigenous Culture"));
        deck.add(card("-", "Richmond",                    tas, 7, null,          "Kangaroos",  "Swimming"));
        return List.copyOf(deck);
    }

    private static Card card(String id, String name, String region, int number,
                             String collection, String animal, String activity) {
        Map<SymbolCategory, Symbol> symbols = new EnumMap<>(SymbolCategory.class);
        if (collection != null) {
            symbols.put(SymbolCategory.GREEN, new Symbol(collection, COLLECTION_VALUES.get(collection)));
        }
        if (animal != null) {
            symbols.put(SymbolCategory.YELLOW, new Symbol(animal, ANIMAL_VALUES.get(animal)));
        }
        if (activity != null) {
            symbols.put(SymbolCategory.BLUE, new Symbol(activity, 0));
        }
        return new Card(id, name, region, number, symbols);
    }
}
