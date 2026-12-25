package za.co.neroland.nerofactions.territory;

import za.co.neroland.nerofactions.content.faction.OutpostFaction;

/** The numbers and arithmetic of territory. Pure. */
public final class SectorRules {

    /** A sector's side in chunks. */
    public static final int CHUNKS = 16;
    /** A sector's side in blocks. */
    public static final int BLOCKS = CHUNKS * 16;
    private static final int SHIFT = 8;

    /** Most influence one faction can have in a sector. */
    public static final int MAX = 1000;
    /** What an outpost's faction starts with. */
    public static final int SEED = 500;
    /** Least influence that holds a sector. */
    public static final int HOLD = 300;
    /** How far the holder must be ahead of the next faction. */
    public static final int LEAD = 100;
    /** Daily drift never lifts a value past this; only players do. */
    public static final int DRIFT_CAP = 600;
    /** How far, in sectors, a faction spreads from its outposts by itself. */
    public static final int REACH = 2;
    /** Ticks a lead must last before a sector changes hands. */
    public static final long HOLD_TICKS = 24_000L;

    /** A contract claimed at a Contract Board. */
    public static final int CONTRACT = 25;
    /** A Guard killed in its own sector. */
    public static final int GUARD_KILL = -15;
    /** A faction war won, at the front the two sides share. */
    public static final int WAR_WON = 150;
    /** A faction war lost, at the same front. */
    public static final int WAR_LOST = -100;

    private SectorRules() {
    }

    /** The sector coordinate a block coordinate lies in. */
    public static int sector(int block) {
        return block >> SHIFT;
    }

    /** The lowest block coordinate of a sector coordinate. */
    public static int origin(int sector) {
        return sector << SHIFT;
    }

    public static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    static int keyX(long key) {
        return (int) (key >> 32);
    }

    static int keyZ(long key) {
        return (int) key;
    }

    /** The faction that leads clearly enough to hold this sector, or {@code NONE}. */
    static OutpostFaction leader(Sector sector) {
        OutpostFaction first = sector.ranked(0);
        int value = sector.influence(first);
        return value >= HOLD && value - sector.influence(sector.ranked(1)) >= LEAD ? first : OutpostFaction.NONE;
    }

    /**
     * Brings the holder up to date with the influence values: a clear lead that has lasted {@link #HOLD_TICKS} takes
     * the sector, and a holder that has fallen below {@link #LEAD} loses its name on it.
     */
    static Sector settle(Sector sector, long clock) {
        OutpostFaction leader = leader(sector);
        if (leader == OutpostFaction.NONE || leader == sector.holder()) {
            Sector next = sector.challenger() == OutpostFaction.NONE ? sector
                    : sector.withChallenger(OutpostFaction.NONE, 0L);
            return next.holder() != OutpostFaction.NONE && next.influence(next.holder()) < LEAD
                    ? next.withHolder(OutpostFaction.NONE) : next;
        }
        if (leader != sector.challenger() || clock < sector.since()) {
            return sector.withChallenger(leader, clock);
        }
        return clock - sector.since() >= HOLD_TICKS ? sector.withHolder(leader) : sector;
    }

    /** Two percent a day, at least one point. */
    static int decay(int value) {
        return value <= 0 ? 0 : value - Math.max(1, value / 50);
    }

    /** {@code value} raised by daily drift, which stops at {@link #DRIFT_CAP} and never lowers a value. */
    static int drift(int value, int points) {
        return value >= DRIFT_CAP ? value : Math.min(DRIFT_CAP, value + Math.max(0, points));
    }

    /** What an enemy holder next door pushes in a day, from the configured daily drift. */
    static int push(int driftPerDay) {
        return Math.round(driftPerDay * 3 / 5F);
    }

    /** What a holder spreads in a day into open ground next door within {@link #REACH}. */
    static int spill(int driftPerDay) {
        return Math.round(driftPerDay * 12 / 5F);
    }
}
