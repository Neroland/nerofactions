package za.co.neroland.nerofactions.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerofactions.content.faction.OutpostFaction;
import za.co.neroland.nerolandcore.map.MapBounds;
import za.co.neroland.nerolandcore.map.MapLayerConformance;
import za.co.neroland.nerolandcore.map.MapLayerInfo;
import za.co.neroland.nerolandcore.map.MapLayerRegistry;
import za.co.neroland.nerolandcore.map.MapMarker;
import za.co.neroland.nerolandcore.map.MapQueryResult;
import za.co.neroland.nerolandcore.map.MapScope;
import za.co.neroland.nerolandcore.map.MapViewer;

/**
 * The outpost layer against Core's {@link MapLayerConformance} (two viewers, far bounds, offline, absent dimension,
 * per-item proximity, identity) and the 48-block clamp: an outpost 60 blocks off stays hidden however wide the
 * requested bounds are, and standing travels as a key plus a colour.
 */
class FactionsMapLayersTest {

    static final ResourceKey<Level> HOME = dim("home_test");
    static final ResourceKey<Level> MOON = dim("moon_test");
    static final UUID VIEWER = UUID.fromString("00000000-0000-4000-8000-000000000001");
    static final UUID STRANGER = UUID.fromString("00000000-0000-4000-8000-000000000002");
    static final UUID THIRD = UUID.fromString("00000000-0000-4000-8000-000000000003");

    static ResourceKey<Level> dim(String path) {
        return ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("nerofactions_test", path));
    }

    /** Seeded outposts: one in reach (footprint 20..40), one whose centre is out of reach but footprint is not,
     *  one 60 blocks off, one far away. The second gets its pin at the footprint's nearest point. The source returns them all; the provider must apply the clamp. */
    static final class Fake implements OutpostMapSource {
        final List<Seen> seen = new ArrayList<>();

        Fake() {
            seen.add(seen(1, OutpostFaction.VOID_CULT, 20, -10, 40, 10));
            seen.add(seen(2, OutpostFaction.SPACE_GUILD, -80, -20, -40, 20));
            seen.add(seen(3, OutpostFaction.MINER_UNION, 0, 60, 20, 80));
            seen.add(seen(4, OutpostFaction.SALVAGERS, 3_000, 3_000, 3_040, 3_040));
        }

        static Seen seen(int x, OutpostFaction f, int minX, int minZ, int maxX, int maxZ) {
            return new Seen(x, f, minX, minZ, maxX, maxZ,
                    new BlockPos((minX + maxX) / 2, 64, (minZ + maxZ) / 2));
        }

        @Override
        public List<Seen> near(ResourceKey<Level> dimension, BlockPos around, int radius) {
            return HOME.equals(dimension) ? List.copyOf(seen) : List.of();
        }

        @Override
        public OutpostStanding standing(UUID viewer, OutpostFaction faction) {
            if (!VIEWER.equals(viewer)) {
                return OutpostStanding.NEUTRAL;
            }
            return faction == OutpostFaction.VOID_CULT ? OutpostStanding.HOSTILE : OutpostStanding.FRIENDLY;
        }
    }

    static FactionsMapLayers provider() {
        Fake fake = new Fake();
        return new FactionsMapLayers(server -> fake);
    }

    static MapViewer at(UUID id, int x, int z) {
        return MapViewer.forTest(id, null, HOME, new BlockPos(x, 64, z));
    }

    @Test
    void conformance() {
        MapLayerConformance.create(provider())
                .viewers(at(VIEWER, 0, 0), at(STRANGER, 5, 0))
                .dimensions(HOME, MOON)
                .bounds(MapBounds.around(0, 0, 512))
                .farBounds(MapBounds.around(20_000, 20_000, 256))
                .forbiddenIds(THIRD)
                .expectEntitledSees(FactionsMapLayers.OUTPOSTS, 2)
                .expectEmpty(FactionsMapLayers.OUTPOSTS_DISCOVERED)
                .expectEmpty(FactionsMapLayers.SECTORS)
                .verify();
    }

    /** The viewer has discovered outpost 1 (also in reach) and a far one at 300..340; nobody else has any. */
    static final class Discovering implements OutpostMapSource {
        final Fake base = new Fake();

        @Override
        public List<Seen> near(ResourceKey<Level> dimension, BlockPos around, int radius) {
            return base.near(dimension, around, radius);
        }

        @Override
        public OutpostStanding standing(UUID viewer, OutpostFaction faction) {
            return base.standing(viewer, faction);
        }

        @Override
        public List<Seen> discovered(UUID viewer, ResourceKey<Level> dimension) {
            if (!VIEWER.equals(viewer) || !HOME.equals(dimension)) {
                return List.of();
            }
            return List.of(base.seen.get(0), Fake.seen(9, OutpostFaction.MINER_UNION, 300, 300, 340, 340));
        }
    }

    static FactionsMapLayers discovering() {
        Discovering source = new Discovering();
        return new FactionsMapLayers(server -> source);
    }

    @Test
    void discoveredLayerConformance() {
        MapLayerConformance.create(discovering())
                .viewers(at(VIEWER, 0, 0), at(STRANGER, 5, 0))
                .dimensions(HOME, MOON)
                .bounds(MapBounds.around(0, 0, 512))
                .farBounds(MapBounds.around(20_000, 20_000, 256))
                .forbiddenIds(THIRD)
                .expectEntitledSees(FactionsMapLayers.OUTPOSTS, 1)
                .expectEntitledSees(FactionsMapLayers.OUTPOSTS_DISCOVERED, 2)
                .expectEmpty(FactionsMapLayers.SECTORS)
                .verify();
        assertEquals(MapScope.DISCOVERED, discovering().layers().get(1).scope());
    }

    private static List<String> ids(MapViewer viewer, MapBounds bounds) {
        MapLayerRegistry.register(discovering());
        MapQueryResult r = MapLayerRegistry.query("nerofactions", viewer, HOME, bounds);
        assertFalse(r.failed());
        List<String> ids = new ArrayList<>();
        r.markers().forEach(m -> ids.add(m.id()));
        r.areas().forEach(a -> ids.add(a.id()));
        return ids;
    }

    /** Held ground at the origin, a contested sector next door and one far away; the same for every viewer. */
    static final class Mapped implements OutpostMapSource {
        final Fake base = new Fake();

        @Override
        public List<Seen> near(ResourceKey<Level> dimension, BlockPos around, int radius) {
            return base.near(dimension, around, radius);
        }

        @Override
        public OutpostStanding standing(UUID viewer, OutpostFaction faction) {
            return base.standing(viewer, faction);
        }

        @Override
        public List<Ground> ground(ResourceKey<Level> dimension) {
            return HOME.equals(dimension) ? List.of(new Ground(0, 0, "Space Guild", 0x3FA9F5, false, 0F),
                    new Ground(-1, 0, "Void Cult", 0x8E44AD, true, 0.75F),
                    new Ground(40, 40, "Salvagers", 0xD98032, false, 0F)) : List.of();
        }
    }

    @Test
    void territoryIsTheSameForEveryone() {
        Mapped source = new Mapped();
        MapLayerConformance.create(new FactionsMapLayers(server -> source))
                .viewers(at(VIEWER, 0, 0), at(STRANGER, 5, 0))
                .dimensions(HOME, MOON)
                .bounds(MapBounds.around(0, 0, 512))
                .farBounds(MapBounds.around(20_000, 20_000, 256))
                .forbiddenIds(THIRD)
                .expectEntitledSees(FactionsMapLayers.SECTORS, 2)
                .expectEntitledSees(FactionsMapLayers.OUTPOSTS, 2)
                .expectEmpty(FactionsMapLayers.OUTPOSTS_DISCOVERED)
                .verify();
    }

    @Test
    void theContestFieldCoversOnlyContestedGroundInView() {
        Mapped source = new Mapped();
        MapLayerRegistry.register(new FactionsMapLayers(server -> source));
        var result = MapLayerRegistry.queryField("nerofactions", at(VIEWER, 0, 0), FactionsMapLayers.CONTEST, HOME,
                new MapBounds(-32, 0, 512, 15));
        assertEquals(2, result.size());
        for (int i = 0; i < result.size(); i++) {
            assertEquals(0.75F, result.value(i));
        }
    }

    @Test
    void discoveredOutpostsStayOnTheMapOffline() {
        List<String> offline = ids(MapViewer.forTest(VIEWER, null, null, null), MapBounds.around(0, 0, 512));
        assertTrue(offline.contains("discovered/1"));
        assertTrue(offline.contains("discovered/9"));
        assertTrue(offline.contains("discovered_area/9"));
        assertFalse(offline.stream().anyMatch(i -> i.startsWith("outpost")), "offline: no proximity items");

        List<String> online = ids(at(VIEWER, 0, 0), MapBounds.around(0, 0, 512));
        assertTrue(online.contains("discovered/1"));
        assertTrue(online.contains("outpost/1"), "proximity stays the same for everyone in range");
        assertTrue(online.contains("outpost/2"), "an undiscovered outpost in reach shows");
        assertFalse(online.contains("discovered/2"));
    }

    @Test
    void discoveredOutpostsRespectTheRequestedBoundsAndTheViewer() {
        assertTrue(ids(at(VIEWER, 0, 0), MapBounds.around(5_000, 5_000, 100)).stream()
                .noneMatch(i -> i.startsWith("discovered")));
        assertTrue(ids(MapViewer.forTest(STRANGER, null, null, null), MapBounds.around(0, 0, 512)).isEmpty());
    }

    @Test
    void layerIsProximityClampedTo48() {
        MapLayerInfo info = provider().layers().get(0);
        assertEquals(MapScope.PROXIMITY, info.scope());
        assertEquals(48, info.proximityRadius());
        assertFalse(info.defaultOnMinimap());
    }

    private static MapQueryResult query(MapViewer viewer, MapBounds bounds) {
        MapLayerRegistry.register(provider());
        MapQueryResult r = MapLayerRegistry.query("nerofactions", viewer, HOME, bounds);
        assertFalse(r.failed());
        return r;
    }

    @Test
    void onlyOutpostsWithin48BlocksShowWhateverTheBounds() {
        MapQueryResult r = query(at(VIEWER, 0, 0), MapBounds.around(0, 0, 8_000));
        String inReach = Long.toHexString(1L);
        String edge = Long.toHexString(2L);
        String sixty = Long.toHexString(3L);
        List<String> ids = new ArrayList<>();
        r.markers().forEach(m -> ids.add(m.id()));
        r.areas().forEach(a -> ids.add(a.id()));
        assertTrue(ids.contains("outpost/" + inReach));
        assertTrue(ids.contains("outpost_area/" + inReach));
        assertTrue(ids.contains("outpost_area/" + edge), "footprint in reach");
        assertTrue(ids.contains("outpost/" + edge), "centre out of reach: pin at the footprint's nearest point");
        assertFalse(ids.stream().anyMatch(i -> i.endsWith(sixty)), "60 blocks off stays hidden");
        assertEquals(4, ids.size());
        MapMarker edgePin = r.markers().stream().filter(m -> m.id().equals("outpost/" + edge)).findFirst()
                .orElseThrow();
        assertEquals(-40, edgePin.x());
        assertEquals(0, edgePin.z());
        // Standing is never colour alone: every drawn footprint has a marker carrying the standing detail.
        r.areas().forEach(a -> {
            String key = a.id().substring("outpost_area/".length());
            MapMarker pin = r.markers().stream().filter(m -> m.id().equals("outpost/" + key)).findFirst()
                    .orElseThrow(() -> new AssertionError("no marker for area " + a.id()));
            assertFalse(pin.details().isEmpty(), "marker for " + key + " carries the standing");
            assertTrue(pin.details().get(0).text().startsWith("map.nerofactions.standing."), pin.details().get(0).text());
        });
    }

    @Test
    void standingIsAKeyAndAColour() {
        MapMarker m = query(at(VIEWER, 0, 0), MapBounds.around(0, 0, 512)).markers().get(0);
        assertEquals(OutpostStanding.HOSTILE.argb(), m.argb());
        assertEquals(OutpostStanding.HOSTILE.key(), m.details().get(0).text());
    }

    @Test
    void offlineOrElsewhereSeesNothing() {
        MapLayerRegistry.register(provider());
        assertTrue(MapLayerRegistry.query("nerofactions", MapViewer.forTest(VIEWER, null, null, null), HOME,
                MapBounds.around(0, 0, 512)).markers().isEmpty());
        assertTrue(MapLayerRegistry.query("nerofactions", MapViewer.forTest(VIEWER, null, MOON, new BlockPos(0, 64, 0)),
                HOME, MapBounds.around(0, 0, 512)).areas().isEmpty());
    }
}
