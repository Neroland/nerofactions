package za.co.neroland.nerofactions.demo;

//? if >=26.3 {
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

import za.co.neroland.nerolandcore.demo.DemoBuildContext;
import za.co.neroland.nerolandcore.demo.DemoFootprint;
import za.co.neroland.nerolandcore.demo.DemoModule;
import za.co.neroland.nerolandcore.demo.DemoRegistry;

import za.co.neroland.nerofactions.NeroFactionsCommon;
import za.co.neroland.nerofactions.command.FactionGallery;
import za.co.neroland.nerofactions.content.FactionDefinitions;
import za.co.neroland.nerofactions.content.faction.FactionArmor;
import za.co.neroland.nerofactions.content.faction.OutpostFaction;
import za.co.neroland.nerofactions.cosmetics.FactionBanners;
import za.co.neroland.nerofactions.registry.NeroFactionsBlocks;
import za.co.neroland.nerofactions.registry.NeroFactionsItems;

// NeroFactions' exhibit in a Neroland Core Nero Mods Demo world. North of the path: one booth for each of the seven
// factions, with its banner, armour, one of its people and its signature machine. South: a Faction Registry and a
// Contract Board to try, a wall of faction tools, a War Table with Sector Standards, and a complete Space Guild outpost to walk into. The outpost is the
// shipped template without a structure start, so visiting it is not recorded. Fixed offsets only, and nothing about the
// player is read or stored.
public final class NeroFactionsDemoModule implements DemoModule {

    private static final DemoFootprint FOOTPRINT = DemoFootprint.of(40, 34);

    private static final float SOUTH = 0.0F;
    private static final float NORTH = 180.0F;

    private static final int BOOTH_X = 2;
    private static final int BOOTH_WIDTH = 5;
    private static final int BOOTH_BACK = 9;
    private static final int BOOTH_FRONT = 14;

    // The outpost's template is 15 x 8 x 13 with its door to the north and two layers of foundation.
    private static final int OUTPOST_X = 22;
    private static final int OUTPOST_Z = 20;

    // Floor, wall and accent of each booth: the palette of the faction's own outpost.
    private record Style(String floor, String wall, String accent) {
    }

    private static final Map<OutpostFaction, Style> STYLES = Map.of(
            OutpostFaction.FREE_COLONISTS, new Style("oak_planks", "stripped_oak_log", "mossy_stone_bricks"),
            OutpostFaction.MINER_UNION, new Style("polished_andesite", "deepslate_bricks", "waxed_cut_copper"),
            OutpostFaction.NERO_CORPORATION,
            new Style("smooth_quartz", "polished_blackstone_bricks", "yellow_terracotta"),
            OutpostFaction.SALVAGERS, new Style("waxed_oxidized_cut_copper", "mud_bricks", "red_terracotta"),
            OutpostFaction.SPACE_GUILD, new Style("smooth_quartz", "polished_deepslate", "blue_terracotta"),
            OutpostFaction.TERRAFORMING_AUTHORITY,
            new Style("smooth_sandstone", "stripped_birch_log", "green_terracotta"),
            OutpostFaction.VOID_CULT, new Style("blackstone", "polished_blackstone_bricks", "purple_terracotta"));

    public static void register() {
        try {
            DemoRegistry.register(new NeroFactionsDemoModule());
        } catch (RuntimeException | LinkageError e) {
            NeroFactionsCommon.LOGGER.warn("[NeroFactions] demo module not registered: {}",
                    e.getClass().getSimpleName());
        }
    }

    @Override
    public String modId() {
        return NeroFactionsCommon.MOD_ID;
    }

    @Override
    public Component displayName() {
        return Component.translatable("demo.nerofactions.name");
    }

    @Override
    public Identifier icon() {
        return Identifier.fromNamespaceAndPath(NeroFactionsCommon.MOD_ID, "textures/block/faction_registry_side.png");
    }

    @Override
    public DemoFootprint footprint() {
        return FOOTPRINT;
    }

    @Override
    public List<Component> guide() {
        return List.of(Component.translatable("demo.nerofactions.guide.1"),
                Component.translatable("demo.nerofactions.guide.2"),
                Component.translatable("demo.nerofactions.guide.3"));
    }

    @Override
    public void build(DemoBuildContext ctx) {
        int x = BOOTH_X;
        for (OutpostFaction faction : OutpostFaction.values()) {
            if (faction != OutpostFaction.NONE) {
                booth(ctx, faction, x);
                x += BOOTH_WIDTH;
            }
        }
        sign(ctx, "factions", 19, 9, BOOTH_BACK + 1);
        counter(ctx);
        territory(ctx);
        outpost(ctx);
    }

    // One faction's booth, open to the path in the south: its machine, one of its people, banner and armour.
    private static void booth(DemoBuildContext ctx, OutpostFaction faction, int x) {
        Style style = STYLES.get(faction);
        fill(ctx, x, 0, BOOTH_BACK, x + BOOTH_WIDTH - 1, 0, BOOTH_FRONT, state(style.floor()));
        fill(ctx, x, 1, BOOTH_BACK, x + BOOTH_WIDTH - 1, 4, BOOTH_BACK, state(style.wall()));
        fill(ctx, x, 5, BOOTH_BACK, x + BOOTH_WIDTH - 1, 5, BOOTH_BACK, state(style.accent()));
        fill(ctx, x, 1, BOOTH_BACK + 1, x, 4, BOOTH_BACK + 1, state(style.wall()));
        ctx.set(ctx.at(x + 3, 1, BOOTH_BACK + 1), state(style.accent()));
        var definition = FactionDefinitions.factionsForServer(ctx.server()).get(faction.factionId());
        if (definition != null) {
            FactionGallery.placeBanner(ctx.level(), ctx.at(x + 3, 2, BOOTH_BACK + 1),
                    FactionBanners.build(ctx.level().registryAccess(), definition));
        }
        FactionGallery.poseResident(ctx.level(), ctx.at(x + 2, 1, BOOTH_BACK + 3), SOUTH, faction,
                faction.ordinal() % 2 == 1);
        for (FactionArmor set : FactionArmor.values()) {
            if (set.factionId().equals(faction.factionId())) {
                FactionGallery.poseArmor(ctx.level(), ctx.at(x + 4, 1, BOOTH_BACK + 2), SOUTH, set);
            }
        }
        Block machine = FactionGallery.machine(faction);
        BlockPos machinePos = ctx.at(x + 1, 1, BOOTH_FRONT - 1);
        ctx.set(machinePos, machine.defaultBlockState());
        if (faction == OutpostFaction.TERRAFORMING_AUTHORITY) {
            ctx.set(machinePos.north(), block("nerolandcore", "creative_battery"));
        }
        ctx.guide(ctx.at(x + 2, 7, BOOTH_BACK + 1), List.of(
                Component.literal(definition == null ? "" : definition.displayName()), machine.getName()));
    }

    // The Faction Registry and Contract Board, near enough that one leads to the other, and one tool of each faction.
    private static void counter(DemoBuildContext ctx) {
        fill(ctx, 3, 0, 20, 18, 0, 25, state("smooth_stone"));
        fill(ctx, 3, 1, 25, 18, 4, 25, state("polished_deepslate"));
        fill(ctx, 3, 5, 25, 18, 5, 25, state("smooth_quartz"));
        fill(ctx, 10, 1, 25, 10, 4, 25, state("smooth_quartz"));
        fill(ctx, 4, 1, 23, 8, 1, 23, state("smooth_quartz"));
        ctx.set(ctx.at(5, 1, 23), NeroFactionsBlocks.FACTION_REGISTRY.get().defaultBlockState());
        ctx.set(ctx.at(7, 1, 23), NeroFactionsBlocks.CONTRACT_BOARD.get().defaultBlockState());
        sign(ctx, "join", 6, 4, 22);
        List<Supplier<? extends ItemLike>> tools = List.of(NeroFactionsItems.SETTLER_MULTITOOL::get,
                NeroFactionsItems.UNION_BREAKER::get, NeroFactionsItems.EXECUTIVE_STAMP::get,
                NeroFactionsItems.SALVAGE_SCANNER::get, NeroFactionsItems.GUILD_GRAPPLE::get,
                NeroFactionsItems.SURVEY_SPADE::get, NeroFactionsItems.RIFT_BLADE::get);
        for (int i = 0; i < tools.size(); i++) {
            ItemFrame frame = new ItemFrame(ctx.level(), ctx.at(17 - i, 2, 24), Direction.NORTH);
            frame.setItem(new ItemStack(tools.get(i).get()), false);
            ctx.level().addFreshEntity(frame);
        }
        sign(ctx, "tools", 14, 4, 23);
    }

    // The War Table over a made-up campaign, and a Sector Standard for ground that is held, contested and unclaimed.
    private static void territory(DemoBuildContext ctx) {
        fill(ctx, 19, 0, 20, 21, 0, 25, state("polished_deepslate"));
        fill(ctx, 19, 1, 25, 21, 4, 25, state("polished_deepslate"));
        fill(ctx, 18, 1, 25, 18, 4, 25, state("smooth_quartz"));
        fill(ctx, 19, 5, 25, 21, 5, 25, state("smooth_quartz"));
        fill(ctx, 19, 1, 24, 21, 1, 24, state("smooth_quartz"));
        FactionGallery.placeStandard(ctx.level(), ctx.at(19, 2, 24), Direction.NORTH, OutpostFaction.SPACE_GUILD, false);
        FactionGallery.placeStandard(ctx.level(), ctx.at(20, 2, 24), Direction.NORTH, OutpostFaction.VOID_CULT, true);
        FactionGallery.placeStandard(ctx.level(), ctx.at(21, 2, 24), Direction.NORTH, OutpostFaction.NONE, false);
        FactionGallery.placeWarTable(ctx.level(), ctx.at(20, 1, 22));
        sign(ctx, "territory", 20, 5, 24);
    }

    // The shipped Space Guild outpost with its Envoy and two Guards standing at their posts. The bounding box drops the
    // lower foundation layer, which would hang below the plot.
    private static void outpost(DemoBuildContext ctx) {
        BlockPos corner = ctx.at(OUTPOST_X, -1, OUTPOST_Z);
        var template = ctx.server().getStructureTemplateManager()
                .get(Identifier.fromNamespaceAndPath(NeroFactionsCommon.MOD_ID, "outpost/space_guild"));
        if (template.isEmpty()) {
            return;
        }
        StructurePlaceSettings settings = new StructurePlaceSettings().setIgnoreEntities(true)
                .setBoundingBox(BoundingBox.fromCorners(corner.above(), corner.offset(14, 7, 12)));
        template.get().placeInWorld(ctx.level(), corner, corner, settings, ctx.level().getRandom(), 2);
        // The banner's patterns come from the faction's definition, so the exhibit hangs its own over the template's.
        var definition = FactionDefinitions.factionsForServer(ctx.server())
                .get(OutpostFaction.SPACE_GUILD.factionId());
        if (definition != null) {
            FactionGallery.placeBanner(ctx.level(), corner.offset(7, 5, 10),
                    state("blue_wall_banner").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH),
                    FactionBanners.build(ctx.level().registryAccess(), definition));
        }
        FactionGallery.poseResident(ctx.level(), corner.offset(7, 3, 7), NORTH, OutpostFaction.SPACE_GUILD, true);
        FactionGallery.poseResident(ctx.level(), corner.offset(3, 3, 4), NORTH, OutpostFaction.SPACE_GUILD, false);
        FactionGallery.poseResident(ctx.level(), corner.offset(11, 3, 4), NORTH, OutpostFaction.SPACE_GUILD, false);
        sign(ctx, "outpost", OUTPOST_X + 7, 5, OUTPOST_Z - 1);
    }

    private static void sign(DemoBuildContext ctx, String stop, int x, int y, int z) {
        ctx.guide(ctx.at(x, y, z), List.of(Component.translatable("demo.nerofactions." + stop + ".title"),
                Component.translatable("demo.nerofactions." + stop + ".try")));
    }

    private static void fill(DemoBuildContext ctx, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (BlockPos pos : BlockPos.betweenClosed(ctx.at(x0, y0, z0), ctx.at(x1, y1, z1))) {
            ctx.set(pos.immutable(), state);
        }
    }

    private static BlockState state(String id) {
        return block("minecraft", id);
    }

    private static BlockState block(String namespace, String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(namespace, id)).defaultBlockState();
    }
}
//?}
