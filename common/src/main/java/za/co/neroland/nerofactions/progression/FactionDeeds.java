package za.co.neroland.nerofactions.progression;

import java.util.List;
import java.util.UUID;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

import za.co.neroland.nerolandcore.deed.Deed;
import za.co.neroland.nerolandcore.deed.Deeds;

import za.co.neroland.nerofactions.NeroFactionsCommon;

/**
 * What NeroFactions tells Neroland Core's deeds each time a player does it, so that another mod (NeroTrophies' Trophy
 * Seasons) can count it. Nothing is stored here and no player is logged. The ids are a public contract: never rename one.
 * A won front is not a deed: it is credited to every member who is online, whatever they did.
 */
public final class FactionDeeds {

    /** Claimed the reward of a finished contract. */
    public static final Identifier CONTRACT_COMPLETED = id("contract_completed");
    /** Stood in a faction outpost they had not found before. */
    public static final Identifier OUTPOST_FOUND = id("outpost_found");
    /** Made one trade at a Faction Trade Terminal. */
    public static final Identifier TERMINAL_TRADE = id("terminal_trade");

    public static final List<Identifier> ALL = List.of(CONTRACT_COMPLETED, OUTPOST_FOUND, TERMINAL_TRADE);

    private FactionDeeds() {
    }

    /** {@code player}, who may be offline, did {@code deed} once. */
    public static void report(MinecraftServer server, UUID player, Identifier deed) {
        Deeds.report(server, player, deed, 1, Deed.UNTIMED);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroFactionsCommon.MOD_ID, path);
    }
}
