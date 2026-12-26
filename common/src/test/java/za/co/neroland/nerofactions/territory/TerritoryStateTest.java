package za.co.neroland.nerofactions.territory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import net.minecraft.resources.Identifier;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerofactions.content.faction.OutpostFaction;

/** The saved form of the territory map, the choice of fronts and the War Table's packed sectors. */
class TerritoryStateTest {

    private static final Identifier OVERWORLD = Identifier.parse("minecraft:overworld");
    private static final OutpostFaction GUILD = OutpostFaction.SPACE_GUILD;
    private static final OutpostFaction CULT = OutpostFaction.VOID_CULT;
    private static final OutpostFaction UNION = OutpostFaction.MINER_UNION;

    private static JsonElement encode(TerritoryState state) {
        return TerritoryState.CODEC.encodeStart(JsonOps.INSTANCE, state).result().orElseThrow();
    }

    private static TerritoryState decode(JsonElement json) {
        return TerritoryState.CODEC.parse(JsonOps.INSTANCE, json).result().orElseThrow();
    }

    @Test
    void everythingAboutASectorSurvivesASave() {
        TerritoryState state = new TerritoryState();
        TerritoryMap map = state.mapOrCreate(OVERWORLD);
        map.found(-2, 3, GUILD, 4L, 0L);
        map.influence(-2, 3, CULT, 900, 12_345L);
        state.fronts(List.of(new FrontRules.Place(OVERWORLD, -2, 3)));

        TerritoryState back = decode(encode(state));
        assertEquals(map.at(-2, 3), back.map(OVERWORLD).at(-2, 3));
        assertEquals(CULT, back.map(OVERWORLD).at(-2, 3).challenger());
        assertEquals(state.fronts(), back.fronts());
    }

    @Test
    void theSavedFormNamesNoPlayer() {
        TerritoryState state = new TerritoryState();
        state.mapOrCreate(OVERWORLD).found(0, 0, GUILD, 0L, 0L);
        String saved = encode(state).toString();
        assertFalse(saved.contains("uuid") || saved.contains("player") || saved.contains("name"), saved);
    }

    @Test
    void unknownFactionsAndExcessValuesAreHarmless() {
        TerritoryState state = decode(JsonParser.parseString("{\"dimensions\":[{\"dimension\":\"minecraft:overworld\","
                + "\"sectors\":[{\"x\":0,\"z\":0,\"outposts\":[\"gone\",\"space_guild\"],\"holder\":\"space_guild\","
                + "\"influence\":{\"space_guild\":99999,\"gone\":40}}]}]}"));
        Sector sector = state.map(OVERWORLD).at(0, 0);
        assertEquals(SectorRules.MAX, sector.influence(GUILD));
        assertEquals(0, sector.influence(OutpostFaction.NONE));
        assertTrue(sector.hasOutpost(GUILD));
        assertEquals(GUILD, sector.owner());
    }

    // --- Fronts ---------------------------------------------------------------------------------

    private static FrontRules.Front front(int x, OutpostFaction one, OutpostFaction other, int strength,
            boolean atOdds) {
        return new FrontRules.Front(new FrontRules.Place(OVERWORLD, x, 0), one, other, strength, atOdds);
    }

    @Test
    void rivalsComeFirstAndEveryPairGetsAFrontBeforeASecondOne() {
        FrontRules.Front strongFriends = front(1, GUILD, UNION, 900, false);
        FrontRules.Front rivals = front(2, GUILD, CULT, 400, true);
        FrontRules.Front sameRivals = front(3, CULT, GUILD, 800, true);
        FrontRules.Front others = front(4, UNION, CULT, 300, false);
        List<FrontRules.Front> chosen =
                FrontRules.choose(List.of(strongFriends, rivals, sameRivals, others), List.of());
        assertEquals(List.of(sameRivals, strongFriends, others), chosen);
    }

    @Test
    void anOpenFrontStaysUntilItIsDecided() {
        FrontRules.Front old = front(1, GUILD, UNION, 100, false);
        FrontRules.Front fresh = front(2, GUILD, CULT, 900, true);
        assertEquals(old, FrontRules.choose(List.of(fresh, old), List.of(old.place())).get(0));
        assertEquals(List.of(fresh), FrontRules.choose(List.of(fresh), List.of(old.place())));
    }

    @Test
    void aWarLandsOnTheFrontBothSidesShare() {
        List<FrontRules.Front> open = List.of(front(1, GUILD, UNION, 100, false), front(2, CULT, GUILD, 100, true));
        assertEquals(open.get(1), FrontRules.shared(open, GUILD, CULT));
        assertNull(FrontRules.shared(open, UNION, CULT));
        assertNull(FrontRules.shared(open, GUILD, GUILD));
        assertEquals(open.get(0), FrontRules.frontOf(open, UNION));
    }

    // --- War Table ------------------------------------------------------------------------------

    @Test
    void aPackedSectorGivesEverythingBack() {
        int tile = SectorTiles.pack(true, 0x12ABEF, 1000, true, true);
        assertTrue(SectorTiles.known(tile) && SectorTiles.held(tile) && SectorTiles.contested(tile)
                && SectorTiles.front(tile));
        assertEquals(0x12ABEF, SectorTiles.colour(tile));
        assertEquals(1F, SectorTiles.level(tile));

        int open = SectorTiles.pack(false, 0x12ABEF, 0, false, false);
        assertTrue(SectorTiles.known(open));
        assertFalse(SectorTiles.held(open) || SectorTiles.contested(open) || SectorTiles.front(open));
        assertEquals(0, SectorTiles.colour(open));
        assertEquals(0F, SectorTiles.level(open));
        assertFalse(SectorTiles.known(0));
    }
}
