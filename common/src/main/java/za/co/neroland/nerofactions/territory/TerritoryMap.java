package za.co.neroland.nerofactions.territory;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiPredicate;

import za.co.neroland.nerofactions.content.faction.OutpostFaction;

/**
 * The sectors of one dimension. Pure: it knows no level, no chunk and no player. A sector exists once an outpost in it
 * has been found, or once a neighbour has spread into it, and goes again when nothing is left in it.
 */
public final class TerritoryMap {

    /** Most sectors one dimension keeps. */
    public static final int MAX_SECTORS = 2048;

    private static final int[][] NEIGHBOURS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** What a change did to a sector. */
    public record Change(Sector before, Sector after) {
        /** The faction that took the sector with this change, or {@code NONE}. */
        public OutpostFaction taken() {
            return before.holder() != after.holder() ? after.holder() : OutpostFaction.NONE;
        }

        /** The faction that ended the fight over the sector with this change, or {@code NONE}. */
        public OutpostFaction won() {
            return before.status() == Sector.Status.CONTESTED ? after.owner() : OutpostFaction.NONE;
        }
    }

    private final Map<Long, Sector> sectors = new LinkedHashMap<>();
    private final ArrayDeque<Long> due = new ArrayDeque<>();
    private long queuedDay = Long.MIN_VALUE;

    public Sector at(int x, int z) {
        return sectors.get(SectorRules.key(x, z));
    }

    public Collection<Sector> sectors() {
        return Collections.unmodifiableCollection(sectors.values());
    }

    void load(Sector sector) {
        if (sectors.size() < MAX_SECTORS && !sector.isBlank()) {
            sectors.putIfAbsent(SectorRules.key(sector.x(), sector.z()), sector);
        }
    }

    private void put(Sector sector) {
        long key = SectorRules.key(sector.x(), sector.z());
        if (sector.isBlank()) {
            sectors.remove(key);
        } else {
            sectors.put(key, sector);
        }
    }

    /** Records an outpost found in a sector. Returns {@code null} when it was already known or there is no room. */
    Change found(int x, int z, OutpostFaction faction, long day, long clock) {
        Sector before = at(x, z);
        if (faction == OutpostFaction.NONE || before != null && before.hasOutpost(faction)) {
            return null;
        }
        if (before == null) {
            if (sectors.size() >= MAX_SECTORS && !makeRoom()) {
                return null;
            }
            before = Sector.empty(x, z, day);
        }
        Sector after = before.withOutpost(faction)
                .withInfluence(faction, Math.max(SectorRules.SEED, before.influence(faction)));
        after = after.holder() == OutpostFaction.NONE && SectorRules.leader(after) == faction
                ? after.withHolder(faction) : SectorRules.settle(after, clock);
        put(after);
        return new Change(before, after);
    }

    /** Drops the weakest sector without an outpost. */
    private boolean makeRoom() {
        Sector weakest = null;
        for (Sector sector : sectors.values()) {
            if (!sector.hasOutpost() && (weakest == null
                    || sector.influence(sector.ranked(0)) < weakest.influence(weakest.ranked(0)))) {
                weakest = sector;
            }
        }
        return weakest != null && sectors.remove(SectorRules.key(weakest.x(), weakest.z())) != null;
    }

    /** Moves one faction's influence in a known sector. Returns {@code null} when there is nothing to move. */
    Change influence(int x, int z, OutpostFaction faction, int points, long clock) {
        Sector before = at(x, z);
        if (before == null || faction == OutpostFaction.NONE || points == 0) {
            return null;
        }
        Sector after = SectorRules.settle(before.withInfluence(faction, before.influence(faction) + points), clock);
        put(after);
        return new Change(before, after);
    }

    /** Lets a challenger's day of waiting run out. Returns {@code null} when nothing changed. */
    Change settle(Sector sector, long clock) {
        Sector after = SectorRules.settle(sector, clock);
        if (after == sector) {
            return null;
        }
        put(after);
        return new Change(sector, after);
    }

    /** Whether {@code faction} has an outpost within {@link SectorRules#REACH} sectors, counted along the grid. */
    boolean reaches(int x, int z, OutpostFaction faction) {
        for (int dx = -SectorRules.REACH; dx <= SectorRules.REACH; dx++) {
            int rest = SectorRules.REACH - Math.abs(dx);
            for (int dz = -rest; dz <= rest; dz++) {
                Sector near = at(x + dx, z + dz);
                if (near != null && near.hasOutpost(faction)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The next sector the drift of {@code day} has not reached yet, or {@code null} when the day is done. */
    Sector nextDue(long day) {
        if (queuedDay != day) {
            queuedDay = day;
            due.clear();
            for (Map.Entry<Long, Sector> entry : sectors.entrySet()) {
                if (entry.getValue().day() != day) {
                    due.add(entry.getKey());
                }
            }
        }
        while (!due.isEmpty()) {
            Sector sector = sectors.get(due.poll());
            if (sector != null && sector.day() != day) {
                return sector;
            }
        }
        return null;
    }

    /**
     * One day's drift for one sector: its holder grows, enemy holders next door push in, holders spread into open
     * ground within reach of their outposts, and ground without an outpost forgets.
     */
    Change drift(Sector before, long day, long clock, int driftPerDay, BiPredicate<OutpostFaction, OutpostFaction> atOdds) {
        Sector after = before;
        if (!before.hasOutpost()) {
            for (OutpostFaction faction : OutpostFaction.values()) {
                if (after.influence(faction) > 0) {
                    after = after.withInfluence(faction, SectorRules.decay(after.influence(faction)));
                }
            }
        }
        OutpostFaction holder = before.holder();
        after = raise(after, holder, driftPerDay);
        for (int[] step : NEIGHBOURS) {
            Sector next = at(before.x() + step[0], before.z() + step[1]);
            OutpostFaction other = next == null ? OutpostFaction.NONE : next.owner();
            if (other == OutpostFaction.NONE) {
                continue;
            }
            if (holder != OutpostFaction.NONE && other != holder) {
                if (atOdds.test(holder, other)) {
                    after = raise(after, other, SectorRules.push(driftPerDay));
                }
            } else if (reaches(before.x(), before.z(), other)) {
                after = raise(after, other, SectorRules.spill(driftPerDay));
            }
        }
        OutpostFaction owner = before.owner();
        if (owner != OutpostFaction.NONE) {
            for (int[] step : NEIGHBOURS) {
                int x = before.x() + step[0];
                int z = before.z() + step[1];
                int spill = SectorRules.spill(driftPerDay);
                if (spill > 0 && at(x, z) == null && sectors.size() < MAX_SECTORS && reaches(x, z, owner)) {
                    put(Sector.empty(x, z, day).withInfluence(owner, spill));
                }
            }
        }
        after = SectorRules.settle(after.onDay(day), clock);
        put(after);
        return new Change(before, after);
    }

    private static Sector raise(Sector sector, OutpostFaction faction, int points) {
        return faction == OutpostFaction.NONE ? sector
                : sector.withInfluence(faction, SectorRules.drift(sector.influence(faction), points));
    }
}
