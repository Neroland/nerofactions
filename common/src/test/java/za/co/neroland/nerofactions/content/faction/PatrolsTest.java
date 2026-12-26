package za.co.neroland.nerofactions.content.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import org.junit.jupiter.api.Test;

/** Where a patrol may walk and when an outpost sends the next one. */
class PatrolsTest {

    @Test
    void aPatrolStaysInTheSectorOfItsOutpost() {
        BoundingBox bounds = Patrols.bounds(new BlockPos(-10, 70, 300));
        assertEquals(-256, bounds.minX());
        assertEquals(-1, bounds.maxX());
        assertEquals(256, bounds.minZ());
        assertEquals(511, bounds.maxZ());
        assertTrue(bounds.isInside(new BlockPos(-256, -60, 511)));
        assertFalse(bounds.isInside(new BlockPos(0, 70, 300)));
    }

    @Test
    void anOutpostRestsBetweenPatrols() {
        assertTrue(Patrols.due(null, 0L));
        assertFalse(Patrols.due(1_000L, 6_999L));
        assertTrue(Patrols.due(1_000L, 7_000L));
        assertTrue(Patrols.due(50_000L, 10L), "the clock was turned back");
    }
}
