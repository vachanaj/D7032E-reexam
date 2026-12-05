package boomerang;

import java.util.*;

/** The Boomerang Australia edition: its 28 cards and its scoring rules. */
public class BoomerangAustralia extends Game {
    public static final int REGION_BONUS = 3;
    public static final List<String> ACTIVITIES =
            List.of("Indigenous Culture", "Bushwalking", "Swimming", "Sightseeing");

    private static final Map<String, Integer> COLLECTION_VALUES =
            Map.of("Leaves", 1, "Wildflowers", 2, "Shells", 3, "Souvenirs", 5);
    private static final Map<String, Integer> ANIMAL_PAIR_VALUES =
            Map.of("Kangaroos", 3, "Emus", 4, "Wombats", 5, "Koalas", 7, "Platypuses", 9);
    /** Index = number of cards with the activity (0..6). */
    private static final int[] ACTIVITY_SCORES = {0, 0, 2, 4, 7, 10, 15};

    private final List<Card> deck = new ArrayList<>();
    private final Map<String, Set<String>> regionSites = new LinkedHashMap<>();
    private final Set<String> claimedRegions = new LinkedHashSet<>();

    public BoomerangAustralia(IServer server, List<IClient> clients) {
        this(server, clients, new Random());
    }

    public BoomerangAustralia(IServer server, List<IClient> clients, Random random) {
        super(server, clients, random);
        initializeDeck();
    }

    // ------------------------------------------------------------------ deck

    private void initializeDeck() {
        String wa = "Western Australia", nt = "Northern Territory", qld = "Queensland",
               sa = "South Australia", nsw = "New South Wales", vic = "Victoria", tas = "Tasmania";
        add("The Bungle Bungles", "A", wa, 1, "Leaves", "", "Indigenous Culture");
        add("The Pinnacles", "B", wa, 1, "", "Kangaroos", "Sightseeing");
        add("Margaret River", "C", wa, 1, "Shells", "Kangaroos", "");
        add("Kalbarri National Park", "D", wa, 1, "Wildflowers", "", "Bushwalking");
        add("Uluru", "E", nt, 4, "", "Emus", "Indigenous Culture");
        add("Kakadu National Park", "F", nt, 4, "", "Wombats", "Sightseeing");
        add("Nitmiluk National Park", "G", nt, 4, "Shells", "Platypuses", "");
        add("King's Canyon", "H", nt, 4, "", "Koalas", "Swimming");
        add("The Great Barrier Reef", "I", qld, 6, "Wildflowers", "", "Sightseeing");
        add("The Whitsundays", "J", qld, 6, "", "Kangaroos", "Indigenous Culture");
        add("Daintree Rainforest", "K", qld, 6, "Souvenirs", "", "Bushwalking");
        add("Surfers Paradise", "L", qld, 6, "Wildflowers", "", "Swimming");
        add("Barossa Valley", "M", sa, 3, "", "Koalas", "Bushwalking");
        add("Lake Eyre", "N", sa, 3, "", "Emus", "Swimming");
        add("Kangaroo Island", "O", sa, 3, "", "Kangaroos", "Bushwalking");
        add("Mount Gambier", "P", sa, 3, "Wildflowers", "", "Sightseeing");
        add("Blue Mountains", "Q", nsw, 5, "", "Wombats", "Indigenous Culture");
        add("Sydney Harbour", "R", nsw, 5, "", "Emus", "Sightseeing");
        add("Bondi Beach", "S", nsw, 5, "", "Wombats", "Swimming");
        add("Hunter Valley", "T", nsw, 5, "", "Emus", "Bushwalking");
        add("Melbourne", "U", vic, 2, "", "Wombats", "Bushwalking");
        add("The MCG", "V", vic, 2, "Leaves", "", "Indigenous Culture");
        add("Twelve Apostles", "W", vic, 2, "Shells", "", "Swimming");
        add("Royal Exhibition Building", "X", vic, 2, "Leaves", "Platypuses", "");
        add("Salamanca Markets", "Y", tas, 7, "Leaves", "Emus", "");
        add("Mount Wellington", "Z", tas, 7, "", "Koalas", "Sightseeing");
        add("Port Arthur", "*", tas, 7, "Leaves", "", "Indigenous Culture");
        add("Richmond", "-", tas, 7, "", "Kangaroos", "Swimming");
    }

    private void add(String name, String letter, String region, int number,
                     String collections, String animals, String activities) {
        deck.add(new Card(name, letter, region, number, collections, animals, activities));
        regionSites.computeIfAbsent(region, r -> new LinkedHashSet<>()).add(letter);
    }

    @Override
    protected List<Card> createDeck() { return new ArrayList<>(deck); }

    public List<Card> getDeck() { return Collections.unmodifiableList(deck); }
    public Set<String> getClaimedRegions() { return Collections.unmodifiableSet(claimedRegions); }

    // ------------------------------------------------------------------ region bonuses (10b i + ii)

    @Override
    protected void awardRoundBonuses() {
        for (Map.Entry<String, Set<String>> region : regionSites.entrySet()) {
            if (claimedRegions.contains(region.getKey())) continue;
            List<Player> completers = new ArrayList<>();
            for (Player p : players) {
                Set<String> visited = new HashSet<>(p.getScoreSheet().getVisitedSites());
                for (Card c : p.getDraft()) visited.add(c.letter);
                if (visited.containsAll(region.getValue())) completers.add(p);
            }
            if (completers.isEmpty()) continue;
            claimedRegions.add(region.getKey());                       // everyone completing now shares the bonus
            for (Player p : completers) {
                p.getScoreSheet().addRegionBonus(REGION_BONUS);
                p.sendMessage("You completed " + region.getKey() + " first and gain " + REGION_BONUS + " bonus points!");
            }
        }
        broadcast("Regions completed so far: " + claimedRegions);
    }

    // ------------------------------------------------------------------ scoring (requirement 10)

    @Override
    public int calculateRoundScore(Player p) {
        List<Card> draft = p.getDraft();
        if (draft.size() != HAND_SIZE)
            throw new IllegalStateException("A finished draft has " + HAND_SIZE + " cards, found " + draft.size());
        ScoreSheet sheet = p.getScoreSheet();

        int throwCatch = throwCatchScore(draft);
        int newSites = sheet.markSitesVisited(draft);
        int collections = collectionsScore(draft);
        int animals = animalsScore(draft);
        sheet.addThrowCatchScore(throwCatch);
        sheet.addCollectionsScore(collections);
        sheet.addAnimalsScore(animals);
        int activity = scoreActivities(p);

        p.sendMessage("This round you scored: Throw&Catch " + throwCatch + ", new sites " + newSites
                + ", collections " + collections + ", animals " + animals + ", activity " + activity
                + "\nYour totals: " + sheet.summary());
        return throwCatch + newSites + collections + animals + activity;
    }

    /** 10a: |Throw number - Catch number| (first and last card of the draft). */
    public static int throwCatchScore(List<Card> draft) {
        if (draft.size() < 2) throw new IllegalArgumentException("Need at least a Throw and a Catch card");
        return Math.abs(draft.get(0).number - draft.get(draft.size() - 1).number);
    }

    /** 10c: sum of item values; a total of 1-7 is doubled, a higher total scores as is. */
    public static int collectionsScore(List<Card> cards) {
        int total = 0;
        for (Card c : cards) total += COLLECTION_VALUES.getOrDefault(c.collections, 0);
        return (total >= 1 && total <= 7) ? total * 2 : total;
    }

    /** 10d: every matching pair of an animal scores that animal's value (4 emus = 2 pairs). */
    public static int animalsScore(List<Card> cards) {
        Map<String, Integer> counts = new HashMap<>();
        for (Card c : cards) if (ANIMAL_PAIR_VALUES.containsKey(c.animals)) counts.merge(c.animals, 1, Integer::sum);
        int score = 0;
        for (Map.Entry<String, Integer> e : counts.entrySet())
            score += (e.getValue() / 2) * ANIMAL_PAIR_VALUES.get(e.getKey());
        return score;
    }

    /** 10e table: 1 card = 0, 2 = 2, 3 = 4, 4 = 7, 5 = 10, 6 = 15. */
    public static int activityPoints(int count) {
        if (count < 0) throw new IllegalArgumentException("count < 0");
        return ACTIVITY_SCORES[Math.min(count, ACTIVITY_SCORES.length - 1)];
    }

    public static int countActivity(List<Card> cards, String activity) {
        int n = 0;
        for (Card c : cards) if (c.activities.equals(activity)) n++;
        return n;
    }

    /** 10e: offer each not-yet-scored activity; the first accepted one is scored and the round's choice ends. */
    private int scoreActivities(Player p) {
        ScoreSheet sheet = p.getScoreSheet();
        List<String> open = new ArrayList<>();
        for (String a : ACTIVITIES) if (!sheet.isActivityScored(a)) open.add(a);   // 10e(ii)
        if (open.isEmpty()) return 0;
        p.sendMessage("You may score one activity this round (each only once per game).");
        for (String activity : open) {
            int count = countActivity(p.getDraft(), activity);
            int points = activityPoints(count);
            if (askYesNo(p, "Score " + activity + " (" + count + " cards) for " + points + " points?")) {
                sheet.recordActivityScore(activity, points);
                return points;                                                      // 10e(i)
            }
        }
        return 0;
    }
}
