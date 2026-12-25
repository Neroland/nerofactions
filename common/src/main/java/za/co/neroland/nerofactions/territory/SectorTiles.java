package za.co.neroland.nerofactions.territory;

/**
 * One sector as one number, for the War Table: the holder's colour (24 bits), its influence in sixteenths of the
 * maximum (4 bits), and whether the sector is known, held, contested and a front. Zero is a sector nobody has found.
 */
public final class SectorTiles {

    /** Sectors along one side of the table, and on the whole table. */
    public static final int SIDE = 9;
    public static final int COUNT = SIDE * SIDE;

    private static final int LEVEL_SHIFT = 24;
    private static final int KNOWN = 1 << 28;
    private static final int HELD = 1 << 29;
    private static final int CONTESTED = 1 << 30;
    private static final int FRONT = 1 << 31;

    private SectorTiles() {
    }

    /** Packs a known sector; {@code colour} is ignored when nobody holds it. */
    public static int pack(boolean held, int colour, int influence, boolean contested, boolean front) {
        int level = Math.max(0, Math.min(15, influence * 15 / SectorRules.MAX));
        return KNOWN | (held ? HELD | colour & 0xFFFFFF : 0) | level << LEVEL_SHIFT | (contested ? CONTESTED : 0)
                | (front ? FRONT : 0);
    }

    public static boolean known(int tile) {
        return (tile & KNOWN) != 0;
    }

    public static boolean held(int tile) {
        return (tile & HELD) != 0;
    }

    public static boolean contested(int tile) {
        return (tile & CONTESTED) != 0;
    }

    public static boolean front(int tile) {
        return (tile & FRONT) != 0;
    }

    /** The holder's colour as {@code 0xRRGGBB}. */
    public static int colour(int tile) {
        return tile & 0xFFFFFF;
    }

    /** The strongest influence, 0 to 1. */
    public static float level(int tile) {
        return (tile >>> LEVEL_SHIFT & 15) / 15F;
    }
}
