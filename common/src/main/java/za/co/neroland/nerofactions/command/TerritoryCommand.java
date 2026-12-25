package za.co.neroland.nerofactions.command;

import java.util.ArrayList;
import java.util.List;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

import za.co.neroland.nerofactions.content.faction.OutpostFaction;
import za.co.neroland.nerofactions.platform.VersionCompat;
import za.co.neroland.nerofactions.territory.SectorRules;
import za.co.neroland.nerofactions.territory.Territory;
import za.co.neroland.nerofactions.territory.TerritoryText;
import za.co.neroland.nerolandcore.command.CommandArguments;

/**
 * {@code /nerofactions territory}: who holds the sector the invoker stands in, and where the open fronts are. Gamemasters
 * can set a faction's influence in the sector. It names factions only.
 */
final class TerritoryCommand {

    private TerritoryCommand() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("territory")
                .executes(ctx -> FactionCommands.runSafely(ctx.getSource(), "territory", () -> show(ctx.getSource())))
                .then(Commands.literal("set").requires(VersionCompat.gamemasters())
                        .then(FactionCommands.factionArgument()
                                .then(Commands.argument("influence", CommandArguments.integer(0, SectorRules.MAX))
                                        .executes(ctx -> FactionCommands.runSafely(ctx.getSource(), "territory set",
                                                () -> set(ctx))))));
    }

    private static int show(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        if (server == null) {
            return FactionCommands.noServer(source);
        }
        if (!Territory.enabled()) {
            source.sendFailure(Component.translatable("command.nerofactions.territory.off"));
            return 0;
        }
        List<Component> lines = new ArrayList<>(TerritoryText.sector(server, source.getLevel().dimension().identifier(),
                BlockPos.containing(source.getPosition())));
        lines.addAll(TerritoryText.fronts(server));
        lines.forEach(line -> source.sendSuccess(() -> line, false));
        return Command.SINGLE_SUCCESS;
    }

    private static int set(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        MinecraftServer server = source.getServer();
        if (server == null) {
            return FactionCommands.noServer(source);
        }
        Identifier id = FactionCommands.resolveFaction(server, ctx);
        OutpostFaction faction = OutpostFaction.NONE;
        for (OutpostFaction candidate : OutpostFaction.values()) {
            if (candidate != OutpostFaction.NONE && candidate.factionId().equals(id)) {
                faction = candidate;
            }
        }
        int influence = IntegerArgumentType.getInteger(ctx, "influence");
        if (!Territory.set(source.getLevel(), BlockPos.containing(source.getPosition()), faction, influence)) {
            source.sendFailure(Component.translatable("command.nerofactions.territory.nowhere"));
            return 0;
        }
        Component shown = TerritoryText.influence(server, faction, influence);
        source.sendSuccess(() -> shown, false);
        return Command.SINGLE_SUCCESS;
    }
}
