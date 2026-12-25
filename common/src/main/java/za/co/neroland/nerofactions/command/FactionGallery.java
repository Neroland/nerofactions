package za.co.neroland.nerofactions.command;

import java.util.ArrayList;
import java.util.List;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import za.co.neroland.nerofactions.block.SectorStandardBlock;
import za.co.neroland.nerofactions.block.WarTableBlockEntity;
import za.co.neroland.nerofactions.content.FactionDefinitions;
import za.co.neroland.nerofactions.content.faction.FactionArmor;
import za.co.neroland.nerofactions.content.faction.OutpostFaction;
import za.co.neroland.nerofactions.content.faction.OutpostResident;
import za.co.neroland.nerofactions.cosmetics.FactionBanners;
import za.co.neroland.nerofactions.platform.VersionCompat;
import za.co.neroland.nerofactions.registry.NeroFactionsBlocks;
import za.co.neroland.nerofactions.registry.NeroFactionsEntities;
import za.co.neroland.nerofactions.territory.SectorTiles;
import za.co.neroland.nerofactions.territory.Territory;

public final class FactionGallery {
    private static final String DISPLAY = "nerofactions.gallery";
    private static final String MARKER = "nerofactions.gallery.origin";
    private static final int WIDTH = 49;
    /** Where the territory booth begins: a standard for each faction and a War Table. */
    private static final int TERRITORY_X = 42;
    private static final int DEPTH = 5;

    private FactionGallery() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("gallery").requires(VersionCompat.gamemasters())
                .then(Commands.argument("origin", BlockPosArgument.blockPos())
                        .executes(ctx -> build(ctx.getSource(), BlockPosArgument.getBlockPos(ctx, "origin"))))
                .then(Commands.literal("clear").then(Commands.argument("origin", BlockPosArgument.blockPos())
                        .executes(ctx -> clear(ctx.getSource(), BlockPosArgument.getBlockPos(ctx, "origin")))));
    }

    private static int build(CommandSourceStack source, BlockPos origin) {
        ServerLevel level = source.getLevel();
        if (!loaded(level, origin)) {
            source.sendFailure(Component.translatable("command.nerofactions.gallery.unavailable"));
            return 0;
        }
        for (BlockPos pos : volume(origin)) {
            if (!level.getBlockState(pos).isAir()) {
                source.sendFailure(Component.translatable("command.nerofactions.gallery.occupied"));
                return 0;
            }
        }
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                level.setBlockAndUpdate(origin.offset(x, 0, z), Blocks.SMOOTH_STONE.defaultBlockState());
            }
        }
        level.setBlockAndUpdate(origin, Blocks.LODESTONE.defaultBlockState());
        var marker = new ArmorStand(level, origin.getX() + 0.5, origin.getY() + 1, origin.getZ() + 0.5);
        marker.setInvisible(true);
        protect(marker);
        marker.setNoGravity(true);
        marker.addTag(DISPLAY);
        marker.addTag(MARKER);
        level.addFreshEntity(marker);
        var definitions = FactionDefinitions.factionsForServer(level.getServer());
        int index = 0;
        for (OutpostFaction faction : OutpostFaction.values()) {
            if (faction == OutpostFaction.NONE) continue;
            BlockPos booth = origin.offset(index++ * 6, 1, 0);
            var definition = definitions.get(faction.factionId());
            if (definition == null) continue;
            level.setBlockAndUpdate(booth.offset(0, 0, 3), NeroFactionsBlocks.FACTION_REGISTRY.get().defaultBlockState());
            level.setBlockAndUpdate(booth.offset(1, 0, 3), NeroFactionsBlocks.CONTRACT_BOARD.get().defaultBlockState());
            level.setBlockAndUpdate(booth.offset(2, 0, 3), NeroFactionsBlocks.TRADE_TERMINAL.get().defaultBlockState());
            ItemStack banner = FactionBanners.build(level.registryAccess(), definition);
            placeBanner(level, booth.offset(3, 0, 3), banner);
            var machine = machine(faction);
            if (machine != null) level.setBlockAndUpdate(booth.offset(4, 0, 3), machine.defaultBlockState());
            addResident(level, booth.offset(1, 0, 1), faction, true);
            addResident(level, booth.offset(3, 0, 1), faction, false);
            for (var set : FactionArmor.values()) {
                if (set.factionId().equals(faction.factionId())) {
                    addArmorStand(level, booth.offset(5, 0, 2), set);
                }
            }
        }
        BlockPos territory = origin.offset(TERRITORY_X, 1, 0);
        int standard = 0;
        for (OutpostFaction faction : OutpostFaction.values()) {
            if (faction != OutpostFaction.NONE) {
                placeStandard(level, territory.offset(standard, 0, 4), Direction.NORTH, faction, standard % 3 == 1);
                standard++;
            }
        }
        placeWarTable(level, territory.offset(3, 0, 2));
        source.sendSuccess(() -> Component.translatable("command.nerofactions.gallery.built"), false);
        return 1;
    }

    /** A Sector Standard that keeps the look it is given here. */
    public static void placeStandard(ServerLevel level, BlockPos pos, Direction facing, OutpostFaction holder,
            boolean contested) {
        level.setBlockAndUpdate(pos, NeroFactionsBlocks.SECTOR_STANDARD.get().defaultBlockState()
                .setValue(SectorStandardBlock.FACING, facing).setValue(SectorStandardBlock.HOLDER, holder)
                .setValue(SectorStandardBlock.CONTESTED, contested));
    }

    /** A War Table with a made-up campaign on it: every faction holds ground, and fronts run where they meet. */
    public static void placeWarTable(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, NeroFactionsBlocks.WAR_TABLE.get().defaultBlockState());
        if (level.getBlockEntity(pos) instanceof WarTableBlockEntity table) {
            table.exhibit(campaign(level));
        }
    }

    // Who holds what on the made-up campaign, one digit per sector: the faction's number, 0 for unknown ground. A
    // sector beside another faction's is contested where the two rows below say so.
    private static final String[] HOLDERS = {
        "001112220", "011112222", "331155222", "333555544", "333655544", "336665444", "766665440", "776660440",
        "077700000"};
    private static final String[] CONTESTS = {
        ".........", "....c....", "..f......", "...c...c.", "..f......", "......f..", ".c.......", "..f......",
        "........."};

    private static int[] campaign(ServerLevel level) {
        var definitions = FactionDefinitions.factionsForServer(level.getServer());
        OutpostFaction[] factions = OutpostFaction.values();
        int[] tiles = new int[SectorTiles.COUNT];
        for (int i = 0; i < tiles.length; i++) {
            int row = i / SectorTiles.SIDE;
            int column = i % SectorTiles.SIDE;
            int number = HOLDERS[row].charAt(column) - '0';
            var definition = number == 0 ? null : definitions.get(factions[number].factionId());
            if (definition != null) {
                char mark = CONTESTS[row].charAt(column);
                int influence = mark == '.' ? 500 + (row * 5 + column * 3) % 6 * 90 : 420;
                tiles[i] = SectorTiles.pack(true, Territory.colour(definition), influence, mark != '.', mark == 'f');
            }
        }
        return tiles;
    }

    /** The signature machine of {@code faction}, or {@code null} for no faction. */
    public static net.minecraft.world.level.block.Block machine(OutpostFaction faction) {
        return switch (faction) {
            case MINER_UNION -> NeroFactionsBlocks.QUOTA_BOARD.get();
            case SPACE_GUILD -> NeroFactionsBlocks.NAVIGATION_BEACON.get();
            case VOID_CULT -> NeroFactionsBlocks.VOID_ALTAR.get();
            case SALVAGERS -> NeroFactionsBlocks.DECONSTRUCTOR.get();
            case FREE_COLONISTS -> NeroFactionsBlocks.COMMUNITY_WORKBENCH.get();
            case TERRAFORMING_AUTHORITY -> NeroFactionsBlocks.ATMOSPHERE_PROCESSOR.get();
            case NERO_CORPORATION -> NeroFactionsBlocks.CORPORATE_TERMINAL.get();
            default -> null;
        };
    }

    /** Stands a faction banner at {@code bannerPos}, facing south, with the patterns and name of the item. */
    public static void placeBanner(ServerLevel level, BlockPos bannerPos, ItemStack banner) {
        if (banner.getItem() instanceof BlockItem bannerItem) {
            placeBanner(level, bannerPos, bannerItem.getBlock().defaultBlockState(), banner);
        }
    }

    /** Places {@code state}, a standing or wall banner, with the patterns and name of the item. */
    public static void placeBanner(ServerLevel level, BlockPos bannerPos,
            net.minecraft.world.level.block.state.BlockState state, ItemStack banner) {
        level.setBlockAndUpdate(bannerPos, state);
        var bannerEntity = level.getBlockEntity(bannerPos);
        if (bannerEntity != null) {
            //? if >=1.20.5 {
            bannerEntity.applyComponentsFromItemStack(banner);
            //?} else {
            /*var tag = bannerEntity.getUpdateTag();
            var patterns = banner.getTagElement("BlockEntityTag");
            if (patterns != null && patterns.contains("Patterns")) {
                tag.put("Patterns", patterns.get("Patterns").copy());
            }
            tag.putString("CustomName", Component.Serializer.toJson(banner.getHoverName()));
            bannerEntity.load(tag);
            *///?}
            bannerEntity.setChanged();
            level.sendBlockUpdated(bannerPos, level.getBlockState(bannerPos), level.getBlockState(bannerPos), 3);
        }
    }

    /**
     * Poses an Envoy or a Guard that stands still, facing {@code yaw}. Like the gallery's own, it is not bound to an
     * outpost, cannot be hurt and never leaves its spot.
     */
    public static void poseResident(ServerLevel level, BlockPos pos, float yaw, OutpostFaction faction, boolean envoy) {
        face(addResident(level, pos, faction, envoy), yaw);
    }

    /** Stands a full set of faction armour, facing {@code yaw}. */
    public static void poseArmor(ServerLevel level, BlockPos pos, float yaw, FactionArmor set) {
        face(addArmorStand(level, pos, set), yaw);
    }

    private static void face(LivingEntity entity, float yaw) {
        entity.setYRot(yaw);
        entity.setYBodyRot(yaw);
        entity.setYHeadRot(yaw);
    }

    private static OutpostResident addResident(ServerLevel level, BlockPos pos, OutpostFaction faction, boolean envoy) {
        OutpostResident resident = envoy ? new za.co.neroland.nerofactions.content.faction.FactionEnvoy(NeroFactionsEntities.ENVOY.get(), level)
                : new za.co.neroland.nerofactions.content.faction.FactionGuard(NeroFactionsEntities.GUARD.get(), level);
        resident.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        resident.setYRot(180);
        resident.displayInGallery(faction);
        protect(resident);
        resident.addTag(DISPLAY);
        level.addFreshEntity(resident);
        return resident;
    }

    private static ArmorStand addArmorStand(ServerLevel level, BlockPos pos, FactionArmor set) {
        var stand = new ArmorStand(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        stand.setYRot(180);
        protect(stand);
        stand.addTag(DISPLAY);
        var slots = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
        for (int i = 0; i < slots.size(); i++) {
            stand.setItemSlot(slots.get(i), new ItemStack(set.pieces().get(i).get()));
        }
        level.addFreshEntity(stand);
        return stand;
    }

    private static int clear(CommandSourceStack source, BlockPos origin) {
        ServerLevel level = source.getLevel();
        if (!loaded(level, origin) || !level.getBlockState(origin).is(Blocks.LODESTONE)
                || level.getEntitiesOfClass(ArmorStand.class, new AABB(origin.above()),
                        entity -> tagged(entity, MARKER)).isEmpty()) {
            source.sendFailure(Component.translatable("command.nerofactions.gallery.unavailable"));
            return 0;
        }
        var bounds = new AABB(origin.getX(), origin.getY(), origin.getZ(),
                origin.getX() + WIDTH, origin.getY() + 4, origin.getZ() + DEPTH);
        level.getEntities((Entity) null, bounds, entity -> tagged(entity, DISPLAY)).forEach(Entity::discard);
        for (BlockPos pos : displayBlocks(origin)) {
            var state = level.getBlockState(pos);
            boolean floor = pos.getY() == origin.getY();
            if ((floor && (state.is(Blocks.SMOOTH_STONE) || pos.equals(origin) && state.is(Blocks.LODESTONE)))
                    || (!floor && (state.getBlock() instanceof net.minecraft.world.level.block.BannerBlock
                        || state.is(NeroFactionsBlocks.FACTION_REGISTRY.get())
                        || state.is(NeroFactionsBlocks.CONTRACT_BOARD.get())
                        || state.is(NeroFactionsBlocks.TRADE_TERMINAL.get())
                        || state.is(NeroFactionsBlocks.QUOTA_BOARD.get())
                        || state.is(NeroFactionsBlocks.NAVIGATION_BEACON.get())
                        || state.is(NeroFactionsBlocks.VOID_ALTAR.get())
                        || state.is(NeroFactionsBlocks.DECONSTRUCTOR.get())
                        || state.is(NeroFactionsBlocks.COMMUNITY_WORKBENCH.get())
                        || state.is(NeroFactionsBlocks.ATMOSPHERE_PROCESSOR.get())
                        || state.is(NeroFactionsBlocks.CORPORATE_TERMINAL.get())
                        || state.is(NeroFactionsBlocks.SECTOR_STANDARD.get())
                        || state.is(NeroFactionsBlocks.WAR_TABLE.get())))) {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }
        source.sendSuccess(() -> Component.translatable("command.nerofactions.gallery.cleared"), false);
        return 1;
    }

    private static boolean tagged(Entity entity, String tag) {
        //? if >=26.1 {
        return entity.entityTags().contains(tag);
        //?} else {
        /*return entity.getTags().contains(tag);
        *///?}
    }

    private static void protect(Entity entity) {
        //? if >=26.3 {
        entity.setPermanentlyInvulnerable(true);
        //?} else {
        /*entity.setInvulnerable(true);
        *///?}
    }

    private static List<BlockPos> displayBlocks(BlockPos origin) {
        List<BlockPos> positions = new ArrayList<>();
        BlockPos.betweenClosed(origin, origin.offset(WIDTH - 1, 0, DEPTH - 1))
                .forEach(pos -> positions.add(pos.immutable()));
        for (int x = 0; x < WIDTH; x++) {
            if (x >= TERRITORY_X) {
                positions.add(origin.offset(x, 1, 4));
            } else if (x % 6 < 5) {
                positions.add(origin.offset(x, 1, 3));
            }
        }
        positions.add(origin.offset(TERRITORY_X + 3, 1, 2));
        return positions;
    }

    private static Iterable<BlockPos> volume(BlockPos origin) {
        return BlockPos.betweenClosed(origin, origin.offset(WIDTH - 1, 3, DEPTH - 1));
    }

    private static boolean loaded(ServerLevel level, BlockPos origin) {
        if (level.isOutsideBuildHeight(origin) || level.isOutsideBuildHeight(origin.above(3))) return false;
        int maxX = (origin.getX() + WIDTH - 1) >> 4;
        int maxZ = (origin.getZ() + DEPTH - 1) >> 4;
        for (int x = origin.getX() >> 4; x <= maxX; x++) {
            for (int z = origin.getZ() >> 4; z <= maxZ; z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null) return false;
            }
        }
        return true;
    }
}
