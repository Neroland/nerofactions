package za.co.neroland.nerofactions.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
//? if <26.4 {
/*import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
*///?}

import za.co.neroland.nerofactions.NeroFactionsCommon;
import za.co.neroland.nerofactions.network.FactionsNetwork;
import za.co.neroland.nerofactions.client.OutpostRenderers;
import za.co.neroland.nerofactions.client.SectorPanel;
import za.co.neroland.nerofactions.client.render.WarTableRenderer;
import za.co.neroland.nerofactions.registry.NeroFactionsBlocks;
import za.co.neroland.nerofactions.registry.NeroFactionsEntities;

/** Fabric client entry point for NeroFactions. */
public final class NeroFactionsFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        NeroFactionsCommon.LOGGER.info("[NeroFactions] Fabric client bootstrap");
        // Clientbound receivers (client-only API) — registered here, off the dedicated server.
        FabricFactionsNetwork.registerClient();
        //? if >=26.4 {
        entityRenderer(NeroFactionsEntities.ENVOY.get(), OutpostRenderers.Envoy::new);
        entityRenderer(NeroFactionsEntities.GUARD.get(), OutpostRenderers.Guard::new);
        net.minecraft.core.Registry.register(
                net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                net.minecraft.resources.ResourceKey.create(
                        net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER,
                        net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(
                                NeroFactionsBlocks.WAR_TABLE_ENTITY.get())),
                (net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<
                        za.co.neroland.nerofactions.block.WarTableBlockEntity, WarTableRenderer.State>)
                        context -> new WarTableRenderer());
        menuScreen(za.co.neroland.nerofactions.registry.NeroFactionsMenus.CONTRACT_BOARD.get(),
                za.co.neroland.nerofactions.client.ContractBoardScreen::new);
        menuScreen(za.co.neroland.nerofactions.registry.NeroFactionsMenus.REGISTRY.get(),
                za.co.neroland.nerofactions.client.RegistryScreen::new);
        //?} else {
        /*EntityRendererRegistry.register(NeroFactionsEntities.ENVOY.get(), OutpostRenderers.Envoy::new);
        EntityRendererRegistry.register(NeroFactionsEntities.GUARD.get(), OutpostRenderers.Guard::new);
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(
                NeroFactionsBlocks.WAR_TABLE_ENTITY.get(), context -> new WarTableRenderer());
        net.minecraft.client.gui.screens.MenuScreens.register(
                za.co.neroland.nerofactions.registry.NeroFactionsMenus.CONTRACT_BOARD.get(),
                za.co.neroland.nerofactions.client.ContractBoardScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(
                za.co.neroland.nerofactions.registry.NeroFactionsMenus.REGISTRY.get(),
                za.co.neroland.nerofactions.client.RegistryScreen::new);
        *///?}

        //? if >=26.4 {
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(SectorPanel.ID,
                graphics -> SectorPanel.render(graphics));
        //?} else if >=1.21.6 {
        /*net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(SectorPanel.ID,
                (graphics, delta) -> SectorPanel.render(graphics));
        *///?} else {
        /*net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register(
                (graphics, delta) -> SectorPanel.render(graphics));
        *///?}

        // Drop any synced mirror caches on leaving a world/server, so one session's faction state
        // can never be shown in the next (or on a server that does not run NeroFactions).
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                FactionsNetwork.clearClientCaches());
    }
    //? if >=26.4 {
    // 26.4 keeps entity renderers and menu screens in client registries; Fabric leaves them open until
    // mod initialisation ends.
    private static <T extends net.minecraft.world.entity.Entity> void entityRenderer(
            net.minecraft.world.entity.EntityType<? extends T> type,
            net.minecraft.client.renderer.entity.EntityRendererProvider<T> provider) {
        net.minecraft.core.Registry.register(
                net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
                net.minecraft.resources.ResourceKey.create(
                        net.minecraft.client.core.registries.ClientRegistries.ENTITY_RENDERER,
                        net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type)),
                provider);
    }

    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>>
            void menuScreen(net.minecraft.world.inventory.MenuType<M> type,
                    net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<M, U> constructor) {
        net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN,
                net.minecraft.resources.ResourceKey.create(
                        net.minecraft.client.core.registries.ClientRegistries.MENU_SCREEN,
                        net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type)),
                constructor);
    }
    //?}
}
