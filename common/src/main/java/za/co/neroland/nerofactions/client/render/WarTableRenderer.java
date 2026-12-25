package za.co.neroland.nerofactions.client.render;

import java.util.Arrays;

import com.mojang.blaze3d.vertex.PoseStack;

//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
//?} else {
/*import za.co.neroland.nerofactions.client.render.compat.BlockEntityRenderState;
import za.co.neroland.nerofactions.client.render.compat.CameraRenderState;
import za.co.neroland.nerofactions.client.render.compat.LegacyBlockEntityRenderer;
import za.co.neroland.nerofactions.client.render.compat.ModelFeatureRenderer;
import za.co.neroland.nerofactions.client.render.compat.SubmitNodeCollector;
*///?}
//? if >=26.1 {
import net.minecraft.client.renderer.state.level.CameraRenderState;
//?} else if >=1.21.9 {
/*import net.minecraft.client.renderer.state.CameraRenderState;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerofactions.block.WarTableBlockEntity;
import za.co.neroland.nerofactions.territory.SectorTiles;
import za.co.neroland.nerolandcore.client.hologram.HologramCache;
import za.co.neroland.nerolandcore.client.hologram.HologramRenderer;
import za.co.neroland.nerolandcore.client.hologram.HologramStyle;
import za.co.neroland.nerolandcore.client.mesh.QuadMesh;

/**
 * The War Table's hologram: a tile per sector in its holder's colour, taller with more influence, north at the north
 * edge. Contested tiles pulse, a front carries an amber marker, and the table's own sector has a white rim. Each
 * table's shape is built once and kept until its sectors change. Client only.
 */
//? if >=1.21.9 {
public final class WarTableRenderer implements BlockEntityRenderer<WarTableBlockEntity, WarTableRenderer.State> {
//?} else {
/*public final class WarTableRenderer implements LegacyBlockEntityRenderer<WarTableBlockEntity, WarTableRenderer.State> {
*///?}

    private static final int RANGE = 32;
    private static final float PX = 1F / 16F;
    /** The hologram's floor just above the table top, and the tallest tile. */
    private static final float FLOOR = 13.2F * PX;
    private static final float TALLEST = 6F * PX;
    private static final float EDGE = 1.7F * PX;
    private static final float STEP = (1F - 2F * EDGE) / SectorTiles.SIDE;
    private static final int AMBER = 0xFFC857;

    private static final HologramCache<Key> MESHES = new HologramCache<>(32);

    private record Key(BlockPos pos, boolean pulsing) {
    }

    /** Per-frame state. */
    public static final class State extends BlockEntityRenderState {
        BlockPos pos = BlockPos.ZERO;
        int[] tiles = new int[0];
        float time;
    }

    /** Forgets every table's shape, on leaving a world. */
    public static void clear() {
        MESHES.clear();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public int getViewDistance() {
        return RANGE;
    }

    /** NeoForge frustum hook (inert elsewhere, so no {@code @Override}). */
    public AABB getRenderBoundingBox(WarTableBlockEntity table) {
        return new AABB(table.getBlockPos()).expandTowards(0, 0.6, 0);
    }

    @Override
    public boolean shouldRender(WarTableBlockEntity table, Vec3 camera) {
        return table.tiles().length == SectorTiles.COUNT
                && Vec3.atCenterOf(table.getBlockPos()).closerThan(camera, RANGE);
    }

    @Override
    public void extractRenderState(WarTableBlockEntity table, State state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay breaking) {
        //? if >=1.21.9 {
        BlockEntityRenderer.super.extractRenderState(table, state, partialTick, camera, breaking);
        //?}
        state.pos = table.getBlockPos();
        state.tiles = table.tiles();
        state.time = table.getLevel() == null ? 0F : table.getLevel().getGameTime() % 24_000L + partialTick;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.tiles.length != SectorTiles.COUNT) {
            return;
        }
        long version = Arrays.hashCode(state.tiles);
        QuadMesh steady = MESHES.get(new Key(state.pos, false), version, () -> steady(state.tiles));
        QuadMesh pulsing = MESHES.get(new Key(state.pos, true), version, () -> pulsing(state.tiles));
        int beat = Math.round(150F + 90F * Mth.sin(state.time * 0.25F));
        draw(steady, HologramStyle.sweeping(0xE6FFFFFF, FLOOR, FLOOR + TALLEST, state.time, 90F), pose, collector);
        draw(pulsing, HologramStyle.steady(beat << 24 | 0xFFFFFF), pose, collector);
    }

    private static void draw(QuadMesh mesh, HologramStyle style, PoseStack pose, SubmitNodeCollector collector) {
        //? if >=1.21.9 {
        HologramRenderer.submit(mesh, style, HologramRenderer.PLAIN, pose, collector);
        //?} else {
        /*HologramRenderer.submit(mesh, style, HologramRenderer.PLAIN, pose, collector.buffers());
        *///?}
    }

    private static float height(int tile) {
        return FLOOR + (0.12F + 0.88F * SectorTiles.level(tile)) * TALLEST;
    }

    private static QuadMesh steady(int[] tiles) {
        QuadMesh.Builder mesh = QuadMesh.builder(1024);
        for (int i = 0; i < tiles.length; i++) {
            float x = EDGE + i % SectorTiles.SIDE * STEP;
            float z = EDGE + i / SectorTiles.SIDE * STEP;
            int tile = tiles[i];
            if (!SectorTiles.known(tile)) {
                // Ground nobody has charted: a faint dot.
                float c = STEP / 2F;
                mesh.box(x + c - 0.004F, FLOOR, z + c - 0.004F, x + c + 0.004F, FLOOR + 0.004F, z + c + 0.004F,
                        QuadMesh.UP, 0x8052D9F2);
            } else if (!SectorTiles.contested(tile)) {
                box(mesh, tile, x, z);
            }
            if (i == SectorTiles.COUNT / 2) {
                float top = (SectorTiles.known(tile) ? height(tile) : FLOOR) + 0.004F;
                mesh.edges(x + 0.002F, FLOOR, z + 0.002F, x + STEP - 0.002F, top, z + STEP - 0.002F, 0.004F, 0xFFFFFFFF);
            }
        }
        return mesh.build();
    }

    private static QuadMesh pulsing(int[] tiles) {
        QuadMesh.Builder mesh = QuadMesh.builder(1024);
        for (int i = 0; i < tiles.length; i++) {
            int tile = tiles[i];
            float x = EDGE + i % SectorTiles.SIDE * STEP;
            float z = EDGE + i / SectorTiles.SIDE * STEP;
            if (SectorTiles.contested(tile)) {
                box(mesh, tile, x, z);
            }
            if (SectorTiles.front(tile)) {
                float c = STEP / 2F;
                float top = height(tile);
                mesh.box(x + c - 0.004F, top, z + c - 0.004F, x + c + 0.004F, top + 0.07F, z + c + 0.004F,
                        QuadMesh.ALL_FACES, 0xFF000000 | AMBER);
                mesh.box(x + c - 0.016F, top + 0.07F, z + c - 0.016F, x + c + 0.016F, top + 0.102F, z + c + 0.016F,
                        QuadMesh.ALL_FACES, 0xFF000000 | AMBER);
            }
        }
        return mesh.build();
    }

    private static void box(QuadMesh.Builder mesh, int tile, float x, float z) {
        int colour = SectorTiles.held(tile) ? SectorTiles.colour(tile) : 0x8A98A8;
        float gap = STEP * 0.07F;
        float top = height(tile);
        mesh.box(x + gap, FLOOR, z + gap, x + STEP - gap, top, z + STEP - gap, QuadMesh.ALL_FACES & ~QuadMesh.DOWN,
                0xB0000000 | colour);
        mesh.edges(x + gap, top - 0.003F, z + gap, x + STEP - gap, top, z + STEP - gap, 0.004F, 0xFF000000 | colour);
    }
}
