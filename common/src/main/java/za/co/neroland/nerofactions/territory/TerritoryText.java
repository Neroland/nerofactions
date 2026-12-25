package za.co.neroland.nerofactions.territory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

import za.co.neroland.nerofactions.content.FactionDefinition;
import za.co.neroland.nerofactions.content.faction.OutpostFaction;

/** What the territory command, the Sector Standard and the War Table say. It names factions and places, never a player. */
public final class TerritoryText {

    private TerritoryText() {
    }

    /** The sector at a position: its holder and state, then every faction's influence there. */
    public static List<Component> sector(MinecraftServer server, Identifier dimension, BlockPos pos) {
        if (!Territory.enabled()) {
            return List.of(Component.translatable("command.nerofactions.territory.off"));
        }
        Sector sector = Territory.sectorAt(server, dimension, pos);
        if (sector == null) {
            return List.of(Component.translatable("command.nerofactions.territory.nowhere"));
        }
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("command.nerofactions.territory.here", name(server, sector.holder()),
                status(sector.status())));
        for (OutpostFaction faction : OutpostFaction.values()) {
            if (sector.influence(faction) > 0) {
                lines.add(influence(server, faction, sector.influence(faction)));
            }
        }
        return lines;
    }

    /** The open fronts: who fights whom, and the middle of the sector. */
    public static List<Component> fronts(MinecraftServer server) {
        List<FrontRules.Front> fronts = Territory.fronts(server);
        if (fronts.isEmpty()) {
            return List.of(Component.translatable("command.nerofactions.territory.no_fronts"));
        }
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("command.nerofactions.territory.fronts"));
        for (FrontRules.Front front : fronts) {
            FrontRules.Place place = front.place();
            lines.add(Component.translatable("command.nerofactions.territory.front", name(server, front.first()),
                    name(server, front.second()), Territory.centre(place.x()), Territory.centre(place.z()),
                    place.dimension().getPath().replace('_', ' ')));
        }
        return lines;
    }

    public static Component influence(MinecraftServer server, OutpostFaction faction, int influence) {
        return Component.translatable("command.nerofactions.territory.influence", name(server, faction), influence);
    }

    public static Component status(Sector.Status status) {
        return Component.translatable("territory.nerofactions.status." + status.name().toLowerCase(Locale.ROOT));
    }

    private static Component name(MinecraftServer server, OutpostFaction faction) {
        FactionDefinition definition = Territory.definition(server, faction);
        return definition == null ? Component.translatable("territory.nerofactions.nobody")
                : Component.literal(definition.displayName());
    }
}
