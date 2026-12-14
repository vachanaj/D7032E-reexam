package boomerang.model;

import java.util.List;

/** A group of sites that gives a bonus to the first player(s) to visit all of them. */
public record Region(String name, List<String> siteIds) {
    public Region {
        siteIds = List.copyOf(siteIds);
    }
}
