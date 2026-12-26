package za.co.neroland.nerofactions.content.faction;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

import za.co.neroland.nerofactions.config.NeroFactionsConfig;
import za.co.neroland.nerofactions.registry.NeroFactionsEntities;
import za.co.neroland.nerofactions.territory.SectorRules;
import za.co.neroland.nerofactions.territory.Territory;
import za.co.neroland.nerolandcore.protection.ClaimChecks;

/**
 * The Guards who walk the ground around an outpost while its faction holds the sector. They set out when somebody visits
 * the outpost, stay inside its sector for one Overworld day, and never set foot on protected land by choice. Nothing here
 * loads a chunk, and the pause between two patrols is kept for the session only.
 */
public final class Patrols {

    private static final long DURATION = 24_000L;
    /** The pause after a patrol sets out before the outpost sends another. */
    private static final long PAUSE = 6_000L;
    private static final int NEAREST = 6;
    private static final int FURTHEST = 24;
    private static final int TRIES = 12;
    private static final int DEPTH = 4_096;

    private static final Map<Place, Long> LAST = new HashMap<>();

    private record Place(Identifier dimension, long sector) {
    }

    private Patrols() {
    }

    /** The whole sector around {@code post}, at any height. */
    static BoundingBox bounds(BlockPos post) {
        int x = SectorRules.origin(SectorRules.sector(post.getX()));
        int z = SectorRules.origin(SectorRules.sector(post.getZ()));
        return new BoundingBox(x, -DEPTH, z, x + SectorRules.BLOCKS - 1, DEPTH, z + SectorRules.BLOCKS - 1);
    }

    /** Whether a new patrol may set out: the last one left long enough ago, or the clock was turned back. */
    static boolean due(Long last, long now) {
        return last == null || now < last || now - last >= PAUSE;
    }

    static void keep(ServerLevel level, OutpostFaction faction, BoundingBox outpost) {
        int wanted = NeroFactionsConfig.TERRITORY_PATROLS.get();
        BlockPos centre = outpost.getCenter();
        Identifier dimension = level.dimension().identifier();
        if (wanted <= 0 || Territory.ownerAt(level.getServer(), dimension, centre) != faction) {
            return;
        }
        Place place = new Place(dimension, SectorRules.key(SectorRules.sector(centre.getX()),
                SectorRules.sector(centre.getZ())));
        long now = Territory.clock(level.getServer());
        if (!due(LAST.get(place), now)) {
            return;
        }
        BoundingBox sector = bounds(centre);
        int walking = level.getEntitiesOfClass(FactionGuard.class,
                new AABB(sector.minX(), sector.minY(), sector.minZ(), sector.maxX() + 1D, sector.maxY(),
                        sector.maxZ() + 1D), guard -> guard.isPatrol() && guard.faction() == faction).size();
        boolean sent = false;
        for (; walking < wanted; walking++) {
            BlockPos post = place(level, outpost, sector, level.getRandom());
            if (post == null) {
                break;
            }
            FactionGuard guard = new FactionGuard(NeroFactionsEntities.GUARD.get(), level);
            guard.setPos(post.getX() + 0.5D, post.getY(), post.getZ() + 0.5D);
            guard.startPatrol(faction, post, now + DURATION);
            sent |= level.addFreshEntity(guard);
        }
        if (sent || walking >= wanted) {
            LAST.put(place, now);
        }
    }

    /** Whether a patrol should go home: its day is over, or its faction no longer holds the ground. */
    static boolean over(ServerLevel level, FactionGuard guard) {
        if (level == null) {
            return true;
        }
        long left = guard.patrolUntil() - Territory.clock(level.getServer());
        return left <= 0 || left > DURATION || NeroFactionsConfig.TERRITORY_PATROLS.get() <= 0
                || Territory.ownerAt(level.getServer(), level.dimension().identifier(), guard.post())
                        != guard.faction();
    }

    private static BlockPos place(ServerLevel level, BoundingBox outpost, BoundingBox sector, RandomSource random) {
        for (int i = 0; i < TRIES; i++) {
            int out = NEAREST + random.nextInt(FURTHEST - NEAREST);
            boolean alongX = random.nextBoolean();
            boolean low = random.nextBoolean();
            int x = alongX ? outpost.minX() + random.nextInt(outpost.maxX() - outpost.minX() + 1)
                    : low ? outpost.minX() - out : outpost.maxX() + out;
            int z = alongX ? low ? outpost.minZ() - out : outpost.maxZ() + out
                    : outpost.minZ() + random.nextInt(outpost.maxZ() - outpost.minZ() + 1);
            BlockPos spot = standable(level, sector, x, z);
            if (spot != null) {
                return spot;
            }
        }
        return null;
    }

    /** The open, dry, unprotected ground at a column that is already loaded, or {@code null}. */
    static BlockPos standable(ServerLevel level, BoundingBox sector, int x, int z) {
        BlockPos column = new BlockPos(x, 0, z);
        if (!sector.isInside(column) || !level.hasChunkAt(column)) {
            return null;
        }
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        BlockPos floor = pos.below();
        return level.getFluidState(floor).isEmpty() && level.getBlockState(floor).isFaceSturdy(level, floor,
                net.minecraft.core.Direction.UP) && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && !ClaimChecks.isProtected(level, pos) ? pos : null;
    }

    public static void clear() {
        LAST.clear();
    }
}
