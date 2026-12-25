package za.co.neroland.nerofactions.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerofactions.content.faction.OutpostFaction;
import za.co.neroland.nerofactions.territory.Sector;
import za.co.neroland.nerofactions.territory.Territory;
import za.co.neroland.nerofactions.territory.TerritoryText;
import za.co.neroland.nerolandcore.registry.BlockCodecs;

/**
 * A pole that flies the banner of the faction holding the sector it stands in, with a lamp that flashes amber while the
 * sector is contested. One a player placed looks again every {@link #INTERVAL} ticks; one placed by a command (the
 * gallery, the demo world) keeps the look it was given.
 */
public final class SectorStandardBlock extends HorizontalDirectionalBlock {

    public static final EnumProperty<OutpostFaction> HOLDER = EnumProperty.create("holder", OutpostFaction.class);
    public static final BooleanProperty CONTESTED = BooleanProperty.create("contested");

    private static final MapCodec<SectorStandardBlock> CODEC = BlockCodecs.simple(SectorStandardBlock::new);
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 16, 12);
    private static final int INTERVAL = 100;

    public SectorStandardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(HOLDER, OutpostFaction.NONE).setValue(CONTESTED, false));
    }

    protected MapCodec<SectorStandardBlock> codec() {
        return CODEC;
    }

    /** The lamp: brightest while contested, dim over ground nobody holds. */
    public static int light(BlockState state) {
        return state.getValue(CONTESTED) ? 12 : state.getValue(HOLDER) == OutpostFaction.NONE ? 4 : 9;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HOLDER, CONTESTED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel server) {
            refresh(state, server, pos);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        refresh(state, level, pos);
    }

    private void refresh(BlockState state, ServerLevel level, BlockPos pos) {
        Sector sector = Territory.enabled()
                ? Territory.sectorAt(level.getServer(), level.dimension().identifier(), pos) : null;
        BlockState now = state.setValue(HOLDER, sector == null ? OutpostFaction.NONE : sector.holder())
                .setValue(CONTESTED, sector != null && sector.status() == Sector.Status.CONTESTED);
        if (now != state) {
            level.setBlock(pos, now, Block.UPDATE_CLIENTS);
        }
        level.scheduleTick(pos, this, INTERVAL);
    }

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
    //?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (hand != net.minecraft.world.InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
    *///?}
        if (level instanceof ServerLevel server && player instanceof ServerPlayer viewer) {
            TerritoryText.sector(server.getServer(), level.dimension().identifier(), pos)
                    .forEach(viewer::sendSystemMessage);
        }
        return InteractionResult.SUCCESS;
    }
}
