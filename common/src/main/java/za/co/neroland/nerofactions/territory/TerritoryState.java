package za.co.neroland.nerofactions.territory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import za.co.neroland.nerofactions.content.faction.OutpostFaction;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;
import za.co.neroland.nerolandcore.data.SavedDataCompat;

/**
 * The world's territory: the sectors of every dimension and the open fronts. World data: it holds no player, and no
 * record of who moved a value, so there is nothing in it to export or erase for anyone.
 */
public final class TerritoryState extends SavedData {

    public static final Identifier ID = Identifier.parse("nerofactions:territory");

    private static final Codec<OutpostFaction> FACTION =
            Codec.STRING.xmap(OutpostFaction::byName, OutpostFaction::getSerializedName);

    private static final Codec<Sector> SECTOR = RecordCodecBuilder.create(inst -> inst.group(
            Codec.INT.fieldOf("x").forGetter(Sector::x),
            Codec.INT.fieldOf("z").forGetter(Sector::z),
            FACTION.listOf().optionalFieldOf("outposts", List.of()).forGetter(TerritoryState::outposts),
            FACTION.optionalFieldOf("holder", OutpostFaction.NONE).forGetter(Sector::holder),
            FACTION.optionalFieldOf("challenger", OutpostFaction.NONE).forGetter(Sector::challenger),
            Codec.LONG.optionalFieldOf("since", 0L).forGetter(Sector::since),
            Codec.LONG.optionalFieldOf("day", 0L).forGetter(Sector::day),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("influence", Map.of())
                    .forGetter(TerritoryState::influence)
    ).apply(inst, TerritoryState::sector));

    private record Row(Identifier dimension, List<Sector> sectors) {
        static final Codec<Row> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Identifier.CODEC.fieldOf("dimension").forGetter(Row::dimension),
                SECTOR.listOf().fieldOf("sectors").forGetter(Row::sectors)
        ).apply(inst, Row::new));
    }

    private static final Codec<FrontRules.Place> PLACE = RecordCodecBuilder.create(inst -> inst.group(
            Identifier.CODEC.fieldOf("dimension").forGetter(FrontRules.Place::dimension),
            Codec.INT.fieldOf("x").forGetter(FrontRules.Place::x),
            Codec.INT.fieldOf("z").forGetter(FrontRules.Place::z)
    ).apply(inst, FrontRules.Place::new));

    static final Codec<TerritoryState> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Row.CODEC.listOf().optionalFieldOf("dimensions", List.of()).forGetter(TerritoryState::rows),
            PLACE.listOf().optionalFieldOf("fronts", List.of()).forGetter(state -> state.fronts)
    ).apply(inst, TerritoryState::load));

    private static final SavedDataType<TerritoryState> TYPE = SavedDataCompat.type(ID, TerritoryState::new, CODEC);

    private final Map<Identifier, TerritoryMap> dimensions = new LinkedHashMap<>();
    private List<FrontRules.Place> fronts = List.of();

    public static TerritoryState get(MinecraftServer server) {
        return SavedDataRecovery.get(server.overworld(), TYPE, TerritoryState::new, ID.toString());
    }

    /** The map of a dimension, or {@code null} when no outpost has been found there. */
    public TerritoryMap map(Identifier dimension) {
        return dimensions.get(dimension);
    }

    TerritoryMap mapOrCreate(Identifier dimension) {
        return dimensions.computeIfAbsent(dimension, id -> new TerritoryMap());
    }

    Map<Identifier, TerritoryMap> dimensions() {
        return dimensions;
    }

    List<FrontRules.Place> fronts() {
        return fronts;
    }

    void fronts(List<FrontRules.Place> next) {
        if (!fronts.equals(next)) {
            fronts = List.copyOf(next);
            setDirty();
        }
    }

    private List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        dimensions.forEach((id, map) -> {
            if (!map.sectors().isEmpty()) {
                rows.add(new Row(id, List.copyOf(map.sectors())));
            }
        });
        return rows;
    }

    private static TerritoryState load(List<Row> rows, List<FrontRules.Place> fronts) {
        TerritoryState state = new TerritoryState();
        for (Row row : rows) {
            TerritoryMap map = state.mapOrCreate(row.dimension());
            row.sectors().forEach(map::load);
        }
        state.fronts = fronts.stream().limit(FrontRules.MAX_FRONTS).toList();
        return state;
    }

    private static List<OutpostFaction> outposts(Sector sector) {
        List<OutpostFaction> found = new ArrayList<>();
        for (OutpostFaction faction : OutpostFaction.values()) {
            if (sector.hasOutpost(faction)) {
                found.add(faction);
            }
        }
        return found;
    }

    private static Map<String, Integer> influence(Sector sector) {
        Map<String, Integer> values = new LinkedHashMap<>();
        for (OutpostFaction faction : OutpostFaction.values()) {
            if (sector.influence(faction) > 0) {
                values.put(faction.getSerializedName(), sector.influence(faction));
            }
        }
        return values;
    }

    private static Sector sector(int x, int z, List<OutpostFaction> outposts, OutpostFaction holder,
            OutpostFaction challenger, long since, long day, Map<String, Integer> influence) {
        Sector sector = Sector.empty(x, z, day);
        for (OutpostFaction faction : outposts) {
            if (faction != OutpostFaction.NONE) {
                sector = sector.withOutpost(faction);
            }
        }
        for (Map.Entry<String, Integer> entry : influence.entrySet()) {
            sector = sector.withInfluence(OutpostFaction.byName(entry.getKey()), entry.getValue());
        }
        return sector.withHolder(holder).withChallenger(challenger, since);
    }
}
