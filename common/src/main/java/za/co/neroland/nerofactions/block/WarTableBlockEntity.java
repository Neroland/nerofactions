package za.co.neroland.nerofactions.block;

import java.util.Arrays;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import za.co.neroland.nerofactions.registry.NeroFactionsBlocks;
import za.co.neroland.nerofactions.territory.SectorTiles;
import za.co.neroland.nerofactions.territory.Territory;

/**
 * What a War Table shows: one {@link SectorTiles} number per sector around it, looked up every {@link #INTERVAL} ticks
 * while a player is near and sent to clients when it changes. It is not saved, unless the table is an exhibit, which
 * keeps the picture it was given. No player is in it.
 */
public final class WarTableBlockEntity extends BlockEntity {

    private static final String KEY = "tiles";
    private static final int INTERVAL = 40;
    private static final double NEAR = 24;

    private int[] tiles = new int[0];
    private boolean exhibit;

    public WarTableBlockEntity(BlockPos pos, BlockState state) {
        super(NeroFactionsBlocks.WAR_TABLE_ENTITY.get(), pos, state);
    }

    /** The picture, row by row from the north-west; empty until the first look. Do not change it. */
    public int[] tiles() {
        return tiles;
    }

    void serverTick(ServerLevel level) {
        if (exhibit || (level.getGameTime() + worldPosition.asLong()) % INTERVAL != 0
                || !level.hasNearbyAlivePlayer(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                        worldPosition.getZ() + 0.5, NEAR)) {
            return;
        }
        Identifier dimension = level.dimension().identifier();
        show(Territory.enabled() ? Territory.tiles(level.getServer(), dimension, worldPosition)
                : new int[SectorTiles.COUNT]);
    }

    /** Shows a fixed picture from now on (the gallery and the demo world). */
    public void exhibit(int[] picture) {
        exhibit = true;
        show(picture.clone());
        setChanged();
    }

    private void show(int[] picture) {
        if (Arrays.equals(picture, tiles)) {
            return;
        }
        tiles = picture;
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void loaded(int[] picture) {
        tiles = picture.length == SectorTiles.COUNT ? picture : new int[0];
        // Only an exhibit is saved with its picture, so on the server a loaded one is an exhibit.
        exhibit = tiles.length > 0;
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        loaded(input.getIntArray(KEY).orElse(new int[0]));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (exhibit) {
            output.putIntArray(KEY, tiles);
        }
    }
    //?} else {
    /*@Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        loaded(read(tag));
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (exhibit) {
            tag.putIntArray(KEY, tiles);
        }
    }
    *///?}

    // 1.21.5 turned CompoundTag's getters into Optionals.
    //? if <1.21.5 {
    /*private static int[] read(CompoundTag tag) {
        return tag.getIntArray(KEY);
    }
    *///?} else if <1.21.6 {
    /*private static int[] read(CompoundTag tag) {
        return tag.getIntArray(KEY).orElse(new int[0]);
    }
    *///?}

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    //? if >=26.4 {
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
    //?} else if >=1.20.5 {
    /*public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
    *///?} else {
    /*public CompoundTag getUpdateTag() {
    *///?}
        CompoundTag tag = new CompoundTag();
        if (tiles.length > 0) {
            tag.putIntArray(KEY, tiles);
        }
        return tag;
    }
}
