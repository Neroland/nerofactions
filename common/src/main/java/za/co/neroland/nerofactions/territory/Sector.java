package za.co.neroland.nerofactions.territory;

import java.util.Arrays;

import za.co.neroland.nerofactions.content.faction.OutpostFaction;

/**
 * One sector of the territory map: a square of {@link SectorRules#CHUNKS} by {@link SectorRules#CHUNKS} chunks with
 * an influence value per faction. World data only: nothing here says who moved a value. Immutable; every change goes
 * through {@link SectorRules} and gives a new sector.
 */
public final class Sector {

    /** What a sector looks like from the outside. */
    public enum Status {
        /** Nobody holds it and no two factions fight over it. */
        OPEN,
        /** Its holder leads clearly. */
        HELD,
        /** Two factions fight over it, or a challenger has taken the lead but not yet held it for a day. */
        CONTESTED
    }

    private static final int COUNT = OutpostFaction.values().length;

    private final int x;
    private final int z;
    private final int outposts;
    private final OutpostFaction holder;
    private final OutpostFaction challenger;
    private final long since;
    private final long day;
    private final int[] influence;

    Sector(int x, int z, int outposts, OutpostFaction holder, OutpostFaction challenger, long since, long day,
            int[] influence) {
        this.x = x;
        this.z = z;
        this.outposts = outposts;
        this.holder = holder;
        this.challenger = challenger;
        this.since = since;
        this.day = day;
        this.influence = Arrays.copyOf(influence, COUNT);
        this.influence[0] = 0;
    }

    static Sector empty(int x, int z, long day) {
        return new Sector(x, z, 0, OutpostFaction.NONE, OutpostFaction.NONE, 0L, day, new int[COUNT]);
    }

    public int x() {
        return x;
    }

    public int z() {
        return z;
    }

    /** The faction that last held the sector for a full day, or {@code NONE}. */
    public OutpostFaction holder() {
        return holder;
    }

    /** The faction that has taken the lead from the holder but not yet for a full day, or {@code NONE}. */
    public OutpostFaction challenger() {
        return challenger;
    }

    /** The Overworld clock (ticks) at which the challenger took the lead. */
    long since() {
        return since;
    }

    /** The Overworld day the daily drift last reached this sector. */
    long day() {
        return day;
    }

    int outpostMask() {
        return outposts;
    }

    public boolean hasOutpost() {
        return outposts != 0;
    }

    public boolean hasOutpost(OutpostFaction faction) {
        return faction != OutpostFaction.NONE && (outposts & 1 << faction.ordinal()) != 0;
    }

    public int influence(OutpostFaction faction) {
        return influence[faction.ordinal()];
    }

    /** The factions with the highest and second highest influence; {@code NONE} where there is none. */
    public OutpostFaction ranked(int place) {
        OutpostFaction first = OutpostFaction.NONE;
        OutpostFaction second = OutpostFaction.NONE;
        for (OutpostFaction faction : OutpostFaction.values()) {
            int value = influence(faction);
            if (value > influence(first)) {
                second = first;
                first = faction;
            } else if (value > influence(second)) {
                second = faction;
            }
        }
        return place == 0 ? first : second;
    }

    public Status status() {
        OutpostFaction leader = SectorRules.leader(this);
        if (holder != OutpostFaction.NONE && leader == holder) {
            return Status.HELD;
        }
        return challenger != OutpostFaction.NONE && holder != OutpostFaction.NONE
                || influence(ranked(1)) >= SectorRules.LEAD ? Status.CONTESTED : Status.OPEN;
    }

    /** The faction whose ground this is right now: the holder while the sector is held, otherwise {@code NONE}. */
    public OutpostFaction owner() {
        return status() == Status.HELD ? holder : OutpostFaction.NONE;
    }

    /** How close the fight is: 0 where one faction is alone, 1 where the two strongest are level. */
    public float contest() {
        int first = influence(ranked(0));
        return first == 0 ? 0F : influence(ranked(1)) / (float) first;
    }

    boolean isBlank() {
        return outposts == 0 && influence(ranked(0)) == 0;
    }

    Sector withOutpost(OutpostFaction faction) {
        return new Sector(x, z, outposts | 1 << faction.ordinal(), holder, challenger, since, day, influence);
    }

    Sector withInfluence(OutpostFaction faction, int value) {
        if (faction == OutpostFaction.NONE) {
            return this;
        }
        int[] next = influence.clone();
        next[faction.ordinal()] = Math.clamp(value, 0, SectorRules.MAX);
        return new Sector(x, z, outposts, holder, challenger, since, day, next);
    }

    Sector withHolder(OutpostFaction newHolder) {
        return new Sector(x, z, outposts, newHolder, OutpostFaction.NONE, 0L, day, influence);
    }

    Sector withChallenger(OutpostFaction faction, long at) {
        return new Sector(x, z, outposts, holder, faction, at, day, influence);
    }

    Sector onDay(long newDay) {
        return new Sector(x, z, outposts, holder, challenger, since, newDay, influence);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Sector s && x == s.x && z == s.z && outposts == s.outposts && holder == s.holder
                && challenger == s.challenger && since == s.since && day == s.day
                && Arrays.equals(influence, s.influence);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * x + z) + Arrays.hashCode(influence);
    }
}
