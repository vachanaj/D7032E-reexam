package boomerang;

import java.util.*;

/** Pure data holder for everything one player has scored so far (totals over all rounds). */
public class ScoreSheet {
    private int throwCatchScore;
    private int collectionsScore;
    private int animalsScore;
    private int regionBonus;
    private final Set<String> visitedSites = new LinkedHashSet<>();
    private final Map<String, Integer> activitiesScore = new LinkedHashMap<>();

    public void addThrowCatchScore(int points) { throwCatchScore += points; }
    public void addCollectionsScore(int points) { collectionsScore += points; }
    public void addAnimalsScore(int points) { animalsScore += points; }
    public void addRegionBonus(int points) { regionBonus += points; }

    /** Marks the cards' sites as visited and returns how many of them were new (= tourist-site points). */
    public int markSitesVisited(Collection<Card> cards) {
        int added = 0;
        for (Card c : cards) if (visitedSites.add(c.letter)) added++;
        return added;
    }

    public boolean isActivityScored(String activity) { return activitiesScore.containsKey(activity); }

    public void recordActivityScore(String activity, int points) {
        if (activitiesScore.containsKey(activity))
            throw new IllegalStateException(activity + " has already been scored this game");
        activitiesScore.put(activity, points);
    }

    public int getThrowCatchScore() { return throwCatchScore; }
    public int getSitesScore() { return visitedSites.size(); }
    public int getCollectionsScore() { return collectionsScore; }
    public int getAnimalsScore() { return animalsScore; }
    public int getRegionBonus() { return regionBonus; }
    public Set<String> getVisitedSites() { return Collections.unmodifiableSet(visitedSites); }
    public Map<String, Integer> getActivitiesScore() { return Collections.unmodifiableMap(activitiesScore); }

    public int getActivitiesTotal() {
        int sum = 0;
        for (int v : activitiesScore.values()) sum += v;
        return sum;
    }

    public int getTotalScore() {
        return throwCatchScore + getSitesScore() + collectionsScore + animalsScore
                + getActivitiesTotal() + regionBonus;
    }

    public String summary() {
        return "Throw&Catch " + throwCatchScore + " | Sites " + getSitesScore()
                + " | Collections " + collectionsScore + " | Animals " + animalsScore
                + " | Activities " + getActivitiesTotal() + " " + activitiesScore
                + " | Region bonus " + regionBonus + " | TOTAL " + getTotalScore();
    }
}
