package za.co.neroland.nerofactions.territory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.BiPredicate;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerofactions.content.faction.OutpostFaction;

/** The rules of the territory map: who holds a sector, how it changes hands and what a day does to it. */
class TerritoryMapTest {

    private static final OutpostFaction GUILD = OutpostFaction.SPACE_GUILD;
    private static final OutpostFaction CULT = OutpostFaction.VOID_CULT;
    private static final OutpostFaction UNION = OutpostFaction.MINER_UNION;
    private static final BiPredicate<OutpostFaction, OutpostFaction> ENEMIES = (one, other) -> true;
    private static final BiPredicate<OutpostFaction, OutpostFaction> FRIENDS = (one, other) -> false;

    private static TerritoryMap withOutpost(OutpostFaction faction) {
        TerritoryMap map = new TerritoryMap();
        assertNotNull(map.found(0, 0, faction, 0L, 0L));
        return map;
    }

    /** Drifts every sector once, as the ticker does over one day. */
    private static void day(TerritoryMap map, long day, BiPredicate<OutpostFaction, OutpostFaction> atOdds) {
        for (Sector next = map.nextDue(day); next != null; next = map.nextDue(day)) {
            map.drift(next, day, day * 24_000L, 5, atOdds);
        }
    }

    @Test
    void sectorsAreSixteenChunkSquaresOnBothSidesOfZero() {
        assertEquals(0, SectorRules.sector(255));
        assertEquals(1, SectorRules.sector(256));
        assertEquals(-1, SectorRules.sector(-1));
        assertEquals(-256, SectorRules.origin(-1));
        long key = SectorRules.key(-3, -7);
        assertEquals(-3, SectorRules.keyX(key));
        assertEquals(-7, SectorRules.keyZ(key));
    }

    @Test
    void theFirstOutpostHoldsItsSectorFromTheStart() {
        TerritoryMap map = withOutpost(GUILD);
        Sector sector = map.at(0, 0);
        assertEquals(GUILD, sector.owner());
        assertEquals(SectorRules.SEED, sector.influence(GUILD));
        assertNull(map.found(0, 0, GUILD, 0L, 0L), "an outpost counts once");
        assertEquals(1, map.sectors().size());
    }

    @Test
    void aSecondOutpostContestsTheSector() {
        TerritoryMap map = withOutpost(GUILD);
        TerritoryMap.Change change = map.found(0, 0, CULT, 0L, 0L);
        assertEquals(OutpostFaction.NONE, change.taken());
        assertEquals(GUILD, map.at(0, 0).holder());
        assertEquals(Sector.Status.CONTESTED, map.at(0, 0).status());
        assertEquals(OutpostFaction.NONE, map.at(0, 0).owner());
        assertEquals(1F, map.at(0, 0).contest());
    }

    @Test
    void aSectorTurnsOnlyAfterALeadHasLastedAWholeDay() {
        TerritoryMap map = withOutpost(GUILD);
        map.influence(0, 0, CULT, 700, 1_000L);
        assertEquals(CULT, map.at(0, 0).challenger());
        assertEquals(GUILD, map.at(0, 0).holder());
        assertNull(map.settle(map.at(0, 0), 1_000L + SectorRules.HOLD_TICKS - 1));
        TerritoryMap.Change turned = map.settle(map.at(0, 0), 1_000L + SectorRules.HOLD_TICKS);
        assertEquals(CULT, turned.taken());
        assertEquals(CULT, turned.won());
        assertEquals(CULT, map.at(0, 0).owner());
    }

    @Test
    void losingTheLeadStartsTheWaitAgain() {
        TerritoryMap map = withOutpost(GUILD);
        map.influence(0, 0, CULT, 700, 0L);
        map.influence(0, 0, GUILD, 150, 20_000L);
        assertEquals(OutpostFaction.NONE, map.at(0, 0).challenger());
        map.influence(0, 0, CULT, 200, 21_000L);
        assertNull(map.settle(map.at(0, 0), 30_000L));
        assertEquals(GUILD, map.at(0, 0).holder());
    }

    @Test
    void influenceStaysInsideItsRangeAndOnlyMovesKnownSectors() {
        TerritoryMap map = withOutpost(GUILD);
        map.influence(0, 0, GUILD, 5_000, 0L);
        assertEquals(SectorRules.MAX, map.at(0, 0).influence(GUILD));
        map.influence(0, 0, GUILD, -5_000, 0L);
        assertEquals(0, map.at(0, 0).influence(GUILD));
        assertNotNull(map.at(0, 0), "ground with an outpost is remembered");
        assertNull(map.influence(9, 9, GUILD, 25, 0L));
        assertNull(map.at(9, 9));
    }

    @Test
    void aHolderGrowsByItselfOnlyUpToTheCap() {
        TerritoryMap map = withOutpost(GUILD);
        day(map, 1, ENEMIES);
        assertEquals(505, map.at(0, 0).influence(GUILD));
        for (int day = 2; day < 60; day++) {
            day(map, day, ENEMIES);
        }
        assertEquals(SectorRules.DRIFT_CAP, map.at(0, 0).influence(GUILD));
    }

    @Test
    void aHolderSpreadsNoFurtherThanItsReach() {
        TerritoryMap map = withOutpost(GUILD);
        for (int day = 1; day < 200; day++) {
            day(map, day, ENEMIES);
        }
        assertEquals(GUILD, map.at(1, 0).owner());
        map.sectors().forEach(sector -> assertTrue(Math.abs(sector.x()) + Math.abs(sector.z()) <= SectorRules.REACH));
    }

    @Test
    void onlyEnemiesPushNextDoor() {
        for (boolean enemies : new boolean[] {true, false}) {
            TerritoryMap map = withOutpost(GUILD);
            map.found(1, 0, CULT, 0L, 0L);
            day(map, 1, enemies ? ENEMIES : FRIENDS);
            assertEquals(enemies ? 3 : 0, map.at(0, 0).influence(CULT));
        }
    }

    @Test
    void groundWithoutAnOutpostForgetsAndGoes() {
        TerritoryMap map = new TerritoryMap();
        map.load(Sector.empty(5, 5, 0L).withInfluence(UNION, 120));
        for (int day = 1; day < 400; day++) {
            day(map, day, ENEMIES);
        }
        assertNull(map.at(5, 5));
        assertTrue(map.sectors().isEmpty());
    }

    @Test
    void aFullMapMakesRoomForAnOutpost() {
        TerritoryMap map = new TerritoryMap();
        for (int i = 0; i < TerritoryMap.MAX_SECTORS + 5; i++) {
            map.load(Sector.empty(i, 50, 0L).withInfluence(UNION, i == 7 ? 1 : 200));
        }
        assertEquals(TerritoryMap.MAX_SECTORS, map.sectors().size());
        assertNotNull(map.found(-1, 0, GUILD, 0L, 0L));
        assertEquals(TerritoryMap.MAX_SECTORS, map.sectors().size());
        assertNull(map.at(7, 50), "the weakest sector made room");
    }

    @Test
    void everySectorDriftsOncePerDay() {
        TerritoryMap map = withOutpost(GUILD);
        map.found(4, 4, CULT, 0L, 0L);
        day(map, 1, FRIENDS);
        assertNull(map.nextDue(1));
        assertFalse(map.nextDue(2) == null);
    }
}
