package za.co.neroland.nerofactions.territory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

import net.minecraft.resources.Identifier;

import za.co.neroland.nerofactions.content.faction.OutpostFaction;

/** Which contested sectors are the server's fronts, and which front an effort lands on. Pure. */
public final class FrontRules {

    /** Most fronts open at once. */
    public static final int MAX_FRONTS = 3;

    private FrontRules() {
    }

    /** Where a front is. */
    public record Place(Identifier dimension, int x, int z) {
    }

    /** One contested sector with the two factions that fight over it, strongest first. */
    public record Front(Place place, OutpostFaction first, OutpostFaction second, int strength, boolean atOdds) {
        public boolean involves(OutpostFaction faction) {
            return faction != OutpostFaction.NONE && (first == faction || second == faction);
        }

        boolean samePair(Front other) {
            return other.involves(first) && other.involves(second);
        }
    }

    /**
     * The fronts for now: open ones stay as long as they are contested, and free places go to rival factions first,
     * then to the strongest fight, one per pair of factions before any pair gets a second.
     */
    static List<Front> choose(Collection<Front> contested, Collection<Place> open) {
        List<Front> chosen = new ArrayList<>();
        for (Place place : open) {
            contested.stream().filter(front -> front.place().equals(place)).findFirst()
                    .filter(front -> chosen.size() < MAX_FRONTS).ifPresent(chosen::add);
        }
        List<Front> rest = new ArrayList<>(contested);
        rest.removeAll(chosen);
        rest.sort(Comparator.comparing(Front::atOdds, Comparator.reverseOrder())
                .thenComparing(Front::strength, Comparator.reverseOrder())
                .thenComparing(front -> front.place().dimension().toString())
                .thenComparingInt(front -> front.place().x()).thenComparingInt(front -> front.place().z()));
        for (boolean repeat : new boolean[] {false, true}) {
            for (Front front : rest) {
                if (chosen.size() < MAX_FRONTS && !chosen.contains(front)
                        && (repeat || chosen.stream().noneMatch(front::samePair))) {
                    chosen.add(front);
                }
            }
        }
        return List.copyOf(chosen);
    }

    /** The first front {@code faction} fights at, or {@code null}. */
    static Front frontOf(List<Front> fronts, OutpostFaction faction) {
        return fronts.stream().filter(front -> front.involves(faction)).findFirst().orElse(null);
    }

    /** The front two factions share, or {@code null}. */
    static Front shared(List<Front> fronts, OutpostFaction one, OutpostFaction other) {
        return one == other ? null : fronts.stream().filter(front -> front.involves(one) && front.involves(other))
                .findFirst().orElse(null);
    }
}
