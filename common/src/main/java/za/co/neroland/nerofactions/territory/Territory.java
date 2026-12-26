package za.co.neroland.nerofactions.territory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import za.co.neroland.nerofactions.map.OutpostMapSource;
import za.co.neroland.nerofactions.NeroFactionsCommon;
import za.co.neroland.nerofactions.content.FactionDefinitions;
import za.co.neroland.nerofactions.config.NeroFactionsConfig;
import za.co.neroland.nerofactions.content.FactionDefinition;
import za.co.neroland.nerofactions.content.faction.FactionAccess;
import za.co.neroland.nerofactions.content.faction.OutpostFaction;
import za.co.neroland.nerofactions.content.faction.OutpostStructure;
import za.co.neroland.nerofactions.content.faction.Patrols;
import za.co.neroland.nerofactions.contracts.ContractService;
import za.co.neroland.nerofactions.membership.FactionMembership;
import za.co.neroland.nerofactions.network.ContractSnapshot;
import za.co.neroland.nerofactions.network.SectorSnapshot;
import za.co.neroland.nerofactions.platform.Services;
import za.co.neroland.nerofactions.progression.RecordGates;
import za.co.neroland.nerofactions.content.FactionTier;
import za.co.neroland.nerofactions.content.FactionTiers;
import za.co.neroland.nerolandcore.event.ThresholdEvents;
import za.co.neroland.nerolandcore.reputation.ReputationApi;

/**
 * Faction territory on the running server: it feeds what players and factions do into {@link TerritoryMap}, runs the
 * daily drift, keeps the fronts, and answers whose ground a place is. It never loads a chunk, and nothing it stores,
 * logs or publishes says who did anything.
 */
public final class Territory {

    /** Fired when a sector changes hands; the scope is the faction that took it, never a place or a player. */
    public static final Identifier TURNED_CHANNEL = Identifier.parse("nerofactions:sector_turned");

    private static final Identifier WAR_CHANNEL = Identifier.parse("neroevents:war_resolved");
    private static final String WAR_SOURCE = "neroevents";

    /** Most sectors the daily drift reaches in one tick. */
    private static final int DRIFT_PER_TICK = 64;
    private static final int SETTLE_INTERVAL = 100;
    private static final int PANEL_INTERVAL = 20;

    /** What each player's client was last told, for this session only; goes with the player object. */
    private static final Map<ServerPlayer, Seen> SEEN = new WeakHashMap<>();

    private static MinecraftServer frontsOf;
    private static List<FrontRules.Front> fronts = List.of();
    private static OutpostFaction victor = OutpostFaction.NONE;

    private record Seen(Identifier dimension, long sector, SectorSnapshot snapshot) {
    }

    private Territory() {
    }

    /** Listens for resolved faction wars. Called once from common init. */
    public static void init() {
        ThresholdEvents.onSourcedCrossing(event -> {
            if (WAR_SOURCE.equals(event.sourceModId()) && WAR_CHANNEL.equals(event.crossing().channel())) {
                warResolved(event.crossing());
            }
        });
    }

    public static boolean enabled() {
        return NeroFactionsConfig.TERRITORY_ENABLED.get();
    }

    // --- Reading --------------------------------------------------------------------------------

    /** The sector at a position, or {@code null} where no faction has a say. */
    public static Sector sectorAt(MinecraftServer server, Identifier dimension, BlockPos pos) {
        if (server == null || !enabled()) {
            return null;
        }
        TerritoryMap map = TerritoryState.get(server).map(dimension);
        return map == null ? null : map.at(SectorRules.sector(pos.getX()), SectorRules.sector(pos.getZ()));
    }

    /** The faction whose ground a position is, or {@code NONE}. */
    public static OutpostFaction ownerAt(MinecraftServer server, Identifier dimension, BlockPos pos) {
        Sector sector = sectorAt(server, dimension, pos);
        return sector == null ? OutpostFaction.NONE : sector.owner();
    }

    /** Whether the player stands on ground their own faction holds, as a Member or better. */
    public static boolean onHomeGround(ServerPlayer player) {
        return isHomeGround(player, player.level(), player.blockPosition());
    }

    /** Whether {@code pos} is ground a faction of the player's holds, as a Member or better. */
    public static boolean isHomeGround(ServerPlayer player, Level level, BlockPos pos) {
        MinecraftServer server = level.getServer();
        OutpostFaction owner = ownerAt(server, level.dimension().identifier(), pos);
        return owner != OutpostFaction.NONE && isMember(server, player, owner);
    }

    static boolean isMember(MinecraftServer server, ServerPlayer player, OutpostFaction faction) {
        FactionDefinition definition = definition(server, faction);
        return definition != null
                && FactionMembership.membershipOf(server, player.getUUID()).contains(definition.id())
                && FactionTiers.tierOf(definition, ReputationApi.getReputation(player.getUUID(), definition.id()))
                        .ordinal() >= FactionTier.MEMBER.ordinal();
    }

    /**
     * How a terminal at {@code pos} treats the player: what its own faction says, and at least the surcharge when the
     * ground belongs to a faction at odds with one the player serves.
     */
    public static FactionAccess terminalAccess(ServerPlayer player, Level level, BlockPos pos, FactionDefinition host) {
        MinecraftServer server = level.getServer();
        FactionAccess access = FactionAccess.evaluate(server, player.getUUID(), host);
        if (access != FactionAccess.OPEN) {
            return access;
        }
        OutpostFaction owner = ownerAt(server, level.dimension().identifier(), pos);
        return isRival(server, player, owner) ? FactionAccess.SURCHARGE : access;
    }

    private static boolean isRival(MinecraftServer server, ServerPlayer player, OutpostFaction owner) {
        FactionDefinition holder = definition(server, owner);
        if (holder == null) {
            return false;
        }
        for (Identifier member : FactionMembership.membershipOf(server, player.getUUID())) {
            OutpostFaction own = byId(member);
            if (own != OutpostFaction.NONE && holder.enemies().contains(member) && isMember(server, player, own)) {
                return true;
            }
        }
        return false;
    }

    /** The percentage the player's trades at {@code pos} improve by: 0 away from home ground. */
    public static int tradePerkPercent(ServerPlayer player, Level level, BlockPos pos) {
        int percent = NeroFactionsConfig.TERRITORY_TRADE_PERCENT.get();
        return percent > 0 && isHomeGround(player, level, pos) ? percent : 0;
    }

    /** Contract reputation with the home-ground bonus, where it applies. */
    public static int contractReputation(ServerPlayer player, int amount) {
        int percent = NeroFactionsConfig.TERRITORY_CONTRACT_PERCENT.get();
        return amount > 0 && percent > 0 && onHomeGround(player)
                ? Math.round(amount * (100 + percent) / 100F) : amount;
    }

    /** Hunger drain with the home-ground relief, where it applies. */
    public static float exhaustion(ServerPlayer player, float amount) {
        int percent = NeroFactionsConfig.TERRITORY_HUNGER_PERCENT.get();
        return amount > 0F && percent > 0 && onHomeGround(player) ? amount * (100 - percent) / 100F : amount;
    }

    /** The open fronts, at most {@link FrontRules#MAX_FRONTS}. */
    public static List<FrontRules.Front> fronts(MinecraftServer server) {
        if (!enabled()) {
            return List.of();
        }
        if (frontsOf != server) {
            chooseFronts(server);
        }
        return fronts;
    }

    /** The front {@code faction} fights at right now, or {@code null}. */
    public static FrontRules.Front frontOf(MinecraftServer server, Identifier faction) {
        return FrontRules.frontOf(fronts(server), byId(faction));
    }

    /** Where the front contracts of the player's factions count, for the Contract Board. */
    public static List<ContractSnapshot.Front> contractFronts(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        List<ContractSnapshot.Front> rows = new ArrayList<>();
        for (Identifier member : FactionMembership.membershipOf(server, player.getUUID())) {
            FrontRules.Front front = frontOf(server, member);
            if (front != null) {
                FactionDefinition rival = definition(server,
                        front.first() == byId(member) ? front.second() : front.first());
                rows.add(new ContractSnapshot.Front(member, rival == null ? "" : rival.displayName(),
                        front.place().dimension(), centre(front.place().x()), centre(front.place().z())));
            }
        }
        return rows;
    }

    /** The middle block of a sector along one axis. */
    public static int centre(int sector) {
        return SectorRules.origin(sector) + SectorRules.BLOCKS / 2;
    }

    static FactionDefinition definition(MinecraftServer server, OutpostFaction faction) {
        return server == null || faction == OutpostFaction.NONE ? null
                : FactionDefinitions.factionsForServer(server).get(faction.factionId());
    }

    static OutpostFaction byId(Identifier id) {
        for (OutpostFaction faction : OutpostFaction.values()) {
            if (faction != OutpostFaction.NONE && faction.factionId().equals(id)) {
                return faction;
            }
        }
        return OutpostFaction.NONE;
    }

    /** Whether either faction names the other as an enemy. */
    static boolean atOdds(MinecraftServer server, OutpostFaction one, OutpostFaction other) {
        FactionDefinition first = definition(server, one);
        FactionDefinition second = definition(server, other);
        return first != null && second != null
                && (first.enemies().contains(second.id()) || second.enemies().contains(first.id()));
    }

    // --- What moves influence -------------------------------------------------------------------

    /** A player stands in an outpost: its sector joins the map the first time anyone does. */
    public static void outpostFound(ServerLevel level, OutpostFaction faction, BlockPos centre) {
        if (!enabled()) {
            return;
        }
        MinecraftServer server = level.getServer();
        TerritoryState state = TerritoryState.get(server);
        int x = SectorRules.sector(centre.getX());
        int z = SectorRules.sector(centre.getZ());
        Identifier dimension = level.dimension().identifier();
        TerritoryMap map = state.map(dimension);
        Sector known = map == null ? null : map.at(x, z);
        if (known != null && known.hasOutpost(faction)) {
            return;
        }
        changed(server, state, dimension,
                state.mapOrCreate(dimension).found(x, z, faction, ContractService.worldDay(server), clock(server)));
    }

    /**
     * A contract claimed at the Contract Board at {@code board}: it counts in the board's own sector when the board
     * stands in an outpost, and at the faction's front anywhere else, so a home base never shows on the map.
     */
    public static void contractClaimed(ServerLevel level, BlockPos board, Identifier faction, boolean frontContract) {
        OutpostFaction own = byId(faction);
        if (!enabled() || own == OutpostFaction.NONE) {
            return;
        }
        MinecraftServer server = level.getServer();
        if (!frontContract && OutpostStructure.outpostAt(level, board) != null
                && move(server, level.dimension().identifier(), SectorRules.sector(board.getX()),
                        SectorRules.sector(board.getZ()), own, SectorRules.CONTRACT)) {
            return;
        }
        FrontRules.Place place = effortPlace(server, own);
        if (place != null) {
            move(server, place.dimension(), place.x(), place.z(), own, SectorRules.CONTRACT);
        }
    }

    /** A player killed a Guard of {@code faction} at {@code pos}. */
    public static void guardKilled(ServerLevel level, BlockPos pos, OutpostFaction faction) {
        if (enabled()) {
            move(level.getServer(), level.dimension().identifier(), SectorRules.sector(pos.getX()),
                    SectorRules.sector(pos.getZ()), faction, SectorRules.GUARD_KILL);
        }
    }

    /** Sets a faction's influence in the sector at {@code pos}, for operators. False where there is no sector. */
    public static boolean set(ServerLevel level, BlockPos pos, OutpostFaction faction, int value) {
        MinecraftServer server = level.getServer();
        Sector sector = sectorAt(server, level.dimension().identifier(), pos);
        if (sector == null || faction == OutpostFaction.NONE) {
            return false;
        }
        move(server, level.dimension().identifier(), sector.x(), sector.z(), faction,
                value - sector.influence(faction));
        return true;
    }

    /** Where a faction's effort away from any outpost goes: its front, or else its weakest outpost sector. */
    private static FrontRules.Place effortPlace(MinecraftServer server, OutpostFaction faction) {
        FrontRules.Front front = FrontRules.frontOf(fronts(server), faction);
        if (front != null) {
            return front.place();
        }
        FrontRules.Place weakest = null;
        int least = Integer.MAX_VALUE;
        for (Map.Entry<Identifier, TerritoryMap> entry : TerritoryState.get(server).dimensions().entrySet()) {
            for (Sector sector : entry.getValue().sectors()) {
                if (sector.hasOutpost(faction) && sector.influence(faction) < least) {
                    least = sector.influence(faction);
                    weakest = new FrontRules.Place(entry.getKey(), sector.x(), sector.z());
                }
            }
        }
        return weakest;
    }

    /** NeroEvents fires the victor first and the loser right after it; on a draw nobody is named victor. */
    private static void warResolved(ThresholdEvents.ThresholdCrossing crossing) {
        OutpostFaction side = byId(Identifier.tryParse(crossing.scope()));
        if (crossing.rising()) {
            victor = side;
            return;
        }
        OutpostFaction winner = victor;
        victor = OutpostFaction.NONE;
        MinecraftServer server = NeroFactionsCommon.REPUTATION_PROVIDER.boundServer();
        if (server == null || !enabled() || winner == OutpostFaction.NONE || side == OutpostFaction.NONE) {
            return;
        }
        FrontRules.Place place = sharedPlace(server, winner, side);
        if (place != null) {
            move(server, place.dimension(), place.x(), place.z(), winner, SectorRules.WAR_WON);
            move(server, place.dimension(), place.x(), place.z(), side, SectorRules.WAR_LOST);
        }
    }

    /** The front two factions share, or else the sector where both have the most to lose. */
    private static FrontRules.Place sharedPlace(MinecraftServer server, OutpostFaction one, OutpostFaction other) {
        FrontRules.Front front = FrontRules.shared(fronts(server), one, other);
        if (front != null) {
            return front.place();
        }
        FrontRules.Place best = null;
        int most = 0;
        for (Map.Entry<Identifier, TerritoryMap> entry : TerritoryState.get(server).dimensions().entrySet()) {
            for (Sector sector : entry.getValue().sectors()) {
                int both = Math.min(sector.influence(one), sector.influence(other));
                if (both > most) {
                    most = both;
                    best = new FrontRules.Place(entry.getKey(), sector.x(), sector.z());
                }
            }
        }
        return best;
    }

    private static boolean move(MinecraftServer server, Identifier dimension, int x, int z, OutpostFaction faction,
            int points) {
        TerritoryState state = TerritoryState.get(server);
        TerritoryMap map = state.map(dimension);
        if (map == null || map.at(x, z) == null) {
            return false;
        }
        changed(server, state, dimension, map.influence(x, z, faction, points, clock(server)));
        return true;
    }

    private static void changed(MinecraftServer server, TerritoryState state, Identifier dimension,
            TerritoryMap.Change change) {
        if (change == null || change.before().equals(change.after())) {
            return;
        }
        state.setDirty();
        boolean founded = change.before().holder() == OutpostFaction.NONE
                && change.after().hasOutpost(change.after().holder());
        OutpostFaction taken = change.taken();
        if (taken != OutpostFaction.NONE && !founded) {
            ThresholdEvents.fire(NeroFactionsCommon.MOD_ID, new ThresholdEvents.ThresholdCrossing(
                    TURNED_CHANNEL, taken.factionId().toString(), 1, 1, true));
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (isMember(server, player, taken)) {
                    RecordGates.onSectorTurned(server, player.getUUID());
                }
            }
        }
        OutpostFaction won = change.won();
        FrontRules.Place place = new FrontRules.Place(dimension, change.after().x(), change.after().z());
        if (won != OutpostFaction.NONE && state.fronts().contains(place)) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (isMember(server, player, won)) {
                    RecordGates.onFrontWon(server, player.getUUID());
                }
            }
        }
    }

    // --- Time -----------------------------------------------------------------------------------

    /** Once per server tick. */
    public static void tick(MinecraftServer server) {
        victor = OutpostFaction.NONE;
        int now = server.getTickCount();
        if (now % PANEL_INTERVAL == 0) {
            updatePanels(server);
        }
        if (!enabled()) {
            return;
        }
        TerritoryState state = TerritoryState.get(server);
        drift(server, state);
        if (now % SETTLE_INTERVAL == 0) {
            long clock = clock(server);
            for (Map.Entry<Identifier, TerritoryMap> entry : state.dimensions().entrySet()) {
                for (Sector sector : List.copyOf(entry.getValue().sectors())) {
                    if (sector.challenger() != OutpostFaction.NONE) {
                        changed(server, state, entry.getKey(), entry.getValue().settle(sector, clock));
                    }
                }
            }
            chooseFronts(server);
        }
    }

    private static void drift(MinecraftServer server, TerritoryState state) {
        int points = NeroFactionsConfig.TERRITORY_DRIFT.get();
        if (points <= 0) {
            return;
        }
        long day = ContractService.worldDay(server);
        long clock = clock(server);
        int left = DRIFT_PER_TICK;
        for (Map.Entry<Identifier, TerritoryMap> entry : state.dimensions().entrySet()) {
            TerritoryMap map = entry.getValue();
            Sector next;
            while (left > 0 && (next = map.nextDue(day)) != null) {
                left--;
                changed(server, state, entry.getKey(),
                        map.drift(next, day, clock, points, (one, other) -> atOdds(server, one, other)));
            }
        }
    }

    private static void chooseFronts(MinecraftServer server) {
        TerritoryState state = TerritoryState.get(server);
        List<FrontRules.Front> contested = new ArrayList<>();
        state.dimensions().forEach((dimension, map) -> {
            for (Sector sector : map.sectors()) {
                if (sector.status() == Sector.Status.CONTESTED) {
                    OutpostFaction first = sector.ranked(0);
                    OutpostFaction second = sector.ranked(1) != OutpostFaction.NONE ? sector.ranked(1)
                            : sector.holder();
                    contested.add(new FrontRules.Front(new FrontRules.Place(dimension, sector.x(), sector.z()),
                            first, second, 2 * sector.influence(second), atOdds(server, first, second)));
                }
            }
        });
        fronts = FrontRules.choose(contested, state.fronts());
        frontsOf = server;
        state.fronts(fronts.stream().map(FrontRules.Front::place).toList());
    }

    /** The Overworld clock in ticks; it runs with the day, so sleeping counts. */
    public static long clock(MinecraftServer server) {
        //? if >=26.1 {
        return server.overworld().getDefaultClockTime();
        //?} else {
        /*return server.overworld().getDayTime();
        *///?}
    }

    /** Forgets the stopped server. */
    public static void onServerStopped() {
        frontsOf = null;
        fronts = List.of();
        victor = OutpostFaction.NONE;
        Patrols.clear();
        SEEN.clear();
    }

    // --- The map --------------------------------------------------------------------------------

    /** Every sector of a dimension with somebody in front, as the map draws it. */
    public static List<OutpostMapSource.Ground> ground(MinecraftServer server, Identifier dimension) {
        TerritoryMap map = server == null || !enabled() ? null : TerritoryState.get(server).map(dimension);
        if (map == null) {
            return List.of();
        }
        List<OutpostMapSource.Ground> ground = new ArrayList<>();
        for (Sector sector : map.sectors()) {
            boolean contested = sector.status() == Sector.Status.CONTESTED;
            FactionDefinition front = definition(server,
                    sector.holder() == OutpostFaction.NONE ? sector.ranked(0) : sector.holder());
            if (front != null && (contested || sector.holder() != OutpostFaction.NONE)) {
                ground.add(new OutpostMapSource.Ground(sector.x(), sector.z(), front.displayName(), colour(front),
                        contested, sector.contest()));
            }
        }
        return ground;
    }

    // --- The War Table --------------------------------------------------------------------------

    /** The sectors around a position, one {@link SectorTiles} number each, row by row from the north-west. */
    public static int[] tiles(MinecraftServer server, Identifier dimension, BlockPos pos) {
        int[] tiles = new int[SectorTiles.COUNT];
        List<FrontRules.Front> open = fronts(server);
        for (int i = 0; i < tiles.length; i++) {
            int dx = i % SectorTiles.SIDE - SectorTiles.SIDE / 2;
            int dz = i / SectorTiles.SIDE - SectorTiles.SIDE / 2;
            Sector sector = sectorAt(server, dimension,
                    pos.offset(dx * SectorRules.BLOCKS, 0, dz * SectorRules.BLOCKS));
            if (sector == null) {
                continue;
            }
            FactionDefinition holder = definition(server, sector.holder());
            FrontRules.Place place = new FrontRules.Place(dimension, sector.x(), sector.z());
            tiles[i] = SectorTiles.pack(holder != null, holder == null ? 0 : colour(holder),
                    sector.influence(sector.ranked(0)), sector.status() == Sector.Status.CONTESTED,
                    open.stream().anyMatch(front -> front.place().equals(place)));
        }
        return tiles;
    }

    // --- The sector panel -----------------------------------------------------------------------

    private static void updatePanels(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Identifier dimension = player.level().dimension().identifier();
            Sector sector = sectorAt(server, dimension, player.blockPosition());
            SectorSnapshot snapshot = view(server, player, dimension, sector);
            long key = sector == null ? 0L : SectorRules.key(sector.x(), sector.z());
            Seen seen = SEEN.get(player);
            Seen now = new Seen(sector == null ? null : dimension, key, snapshot);
            if (!now.equals(seen)) {
                SEEN.put(player, now);
                if (seen != null || snapshot.known()) {
                    Services.NETWORK.sendToPlayer(player, snapshot);
                }
            }
        }
    }

    /** What one player may know about the sector they stand in. */
    public static SectorSnapshot view(MinecraftServer server, ServerPlayer player, Identifier dimension,
            Sector sector) {
        if (sector == null) {
            return SectorSnapshot.NOWHERE;
        }
        OutpostFaction own = OutpostFaction.NONE;
        for (Identifier member : FactionMembership.membershipOf(server, player.getUUID())) {
            OutpostFaction faction = byId(member);
            if (faction != OutpostFaction.NONE && (own == OutpostFaction.NONE || faction == sector.holder()
                    || own != sector.holder() && sector.influence(faction) > sector.influence(own))) {
                own = faction;
            }
        }
        OutpostFaction owner = sector.owner();
        FrontRules.Place place = new FrontRules.Place(dimension, sector.x(), sector.z());
        return new SectorSnapshot(true, side(server, sector, sector.holder()), side(server, sector, own),
                sector.status(), owner != OutpostFaction.NONE && isMember(server, player, owner),
                isRival(server, player, owner),
                fronts(server).stream().anyMatch(front -> front.place().equals(place)));
    }

    private static SectorSnapshot.Side side(MinecraftServer server, Sector sector, OutpostFaction faction) {
        FactionDefinition definition = definition(server, faction);
        return definition == null ? SectorSnapshot.Side.NOBODY
                : new SectorSnapshot.Side(definition.displayName(), colour(definition), sector.influence(faction));
    }

    /** A faction's own colour as {@code 0xRRGGBB}. */
    public static int colour(FactionDefinition faction) {
        try {
            return Integer.parseInt(faction.color().substring(1), 16) & 0xFFFFFF;
        } catch (RuntimeException malformed) {
            return 0xFFFFFF;
        }
    }
}
