package boomerang.scoring;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import boomerang.model.PlayerId;
import boomerang.model.PlayerSheet;
import boomerang.model.Region;

/**
 * Flat bonus for the first player(s) to visit every site of a region. Players completing the same
 * region in the same round all receive it; later completions score nothing.
 * Stateless: "already claimed" is derived from the sheets.
 */
public final class RegionBonus implements GameBonus {
    public static final String NAME = "Region bonus";
    private final List<Region> regions;
    private final int points;

    public RegionBonus(List<Region> regions, int points) {
        this.regions = List.copyOf(regions);
        this.points = points;
    }

    @Override
    public String name() { return NAME; }

    @Override
    public Map<PlayerId, Integer> award(Map<PlayerId, PlayerSheet> sheets) {
        Map<PlayerId, Integer> awards = new LinkedHashMap<>();
        for (Region region : regions) {
            boolean claimedEarlier = sheets.values().stream().anyMatch(s -> s.hasCompletedRegion(region.name()));
            for (PlayerSheet sheet : sheets.values()) {
                boolean newlyComplete = !sheet.hasCompletedRegion(region.name())
                        && sheet.visitedSites().containsAll(region.siteIds());
                if (newlyComplete) {
                    sheet.markRegionCompleted(region.name());
                    if (!claimedEarlier) {
                        awards.merge(sheet.id(), points, Integer::sum);
                    }
                }
            }
        }
        return awards;
    }
}
