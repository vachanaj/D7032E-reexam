package boomerang.scoring;

import java.util.HashSet;
import java.util.Set;

import boomerang.model.Card;
import boomerang.model.PlayerSheet;

/** One point per site not visited in an earlier round. */
public final class SitesRule implements ScoringRule {
    public static final String NAME = "Tourist Sites";
    private final int pointsPerSite;

    public SitesRule(int pointsPerSite) {
        this.pointsPerSite = pointsPerSite;
    }

    @Override
    public String name() { return NAME; }

    @Override
    public int score(RoundContext ctx, PlayerSheet sheet) {
        Set<String> fresh = new HashSet<>();
        for (Card c : ctx.roundCards()) {
            if (!sheet.hasVisited(c.siteId())) {
                fresh.add(c.siteId());
            }
        }
        return fresh.size() * pointsPerSite;
    }
}
