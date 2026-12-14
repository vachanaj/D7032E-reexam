package boomerang.model;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * A player's persistent score sheet across the four rounds. Pure state, no I/O.
 * It is the only object scoring rules read cross-round information from.
 */
public final class PlayerSheet {
    private final PlayerId id;
    private int totalScore;
    private final Set<String> visitedSites = new LinkedHashSet<>();
    private final Set<String> completedRegions = new LinkedHashSet<>();
    private final Map<String, Set<String>> usedChoices = new HashMap<>();
    private final Map<String, Integer> categoryTotals = new LinkedHashMap<>();

    public PlayerSheet(PlayerId id) {
        this.id = Objects.requireNonNull(id, "id");
    }

    public PlayerId id() { return id; }

    public int totalScore() { return totalScore; }

    /** Adds points to a named category and to the grand total. */
    public void addPoints(String category, int points) {
        categoryTotals.merge(category, points, Integer::sum);
        totalScore += points;
    }

    public int categoryTotal(String category) {
        return categoryTotals.getOrDefault(category, 0);
    }

    public Map<String, Integer> categoryTotals() {
        return Collections.unmodifiableMap(categoryTotals);
    }

    public boolean hasVisited(String siteId) { return visitedSites.contains(siteId); }

    public void markVisited(String siteId) { visitedSites.add(siteId); }

    public Set<String> visitedSites() { return Collections.unmodifiableSet(visitedSites); }

    public boolean hasCompletedRegion(String region) { return completedRegions.contains(region); }

    public void markRegionCompleted(String region) { completedRegions.add(region); }

    public Set<String> completedRegions() { return Collections.unmodifiableSet(completedRegions); }

    /** True if the choice (e.g. activity "Swimming") was already scored for this rule in an earlier round. */
    public boolean hasUsedChoice(String rule, String choice) {
        return usedChoices.getOrDefault(rule, Set.of()).contains(choice);
    }

    public void markChoiceUsed(String rule, String choice) {
        usedChoices.computeIfAbsent(rule, r -> new LinkedHashSet<>()).add(choice);
    }
}
