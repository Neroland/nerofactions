package za.co.neroland.nerofactions.neoforge;

import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
//? if <26.4 {
/*import net.neoforged.neoforge.client.event.EntityRenderersEvent;
*///?}
import net.neoforged.neoforge.common.NeoForge;
import za.co.neroland.nerofactions.network.FactionsNetwork;
import za.co.neroland.nerofactions.client.OutpostRenderers;
import za.co.neroland.nerofactions.client.SectorPanel;
import za.co.neroland.nerofactions.client.render.WarTableRenderer;
import za.co.neroland.nerofactions.registry.NeroFactionsBlocks;
import za.co.neroland.nerofactions.registry.NeroFactionsEntities;

public final class NeoForgeFactionsClient {
    private NeoForgeFactionsClient() {
    }

    public static void init(net.neoforged.bus.api.IEventBus modBus) {
        //? if >=26.4 {
        // 26.4 keeps entity renderers and menu screens in client registries, filled through RegisterEvent.
        modBus.addListener(NeoForgeFactionsClient::onRegisterClient);
        //?} else {
        /*modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(NeroFactionsEntities.ENVOY.get(), OutpostRenderers.Envoy::new);
            event.registerEntityRenderer(NeroFactionsEntities.GUARD.get(), OutpostRenderers.Guard::new);
            event.registerBlockEntityRenderer(NeroFactionsBlocks.WAR_TABLE_ENTITY.get(), context -> new WarTableRenderer());
        });
        *///?}
        //? if >=1.20.4 && <26.4 {
        /*modBus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) ->
                event.register(za.co.neroland.nerofactions.registry.NeroFactionsMenus.CONTRACT_BOARD.get(),
                        za.co.neroland.nerofactions.client.ContractBoardScreen::new));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) ->
                event.register(za.co.neroland.nerofactions.registry.NeroFactionsMenus.REGISTRY.get(),
                        za.co.neroland.nerofactions.client.RegistryScreen::new));
        *///?} else if <1.20.4 {
        /*// NeoForge 20.2 / 20.3 have no RegisterMenuScreensEvent: screens go through vanilla MenuScreens in client setup.
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            net.minecraft.client.gui.screens.MenuScreens.register(
                    za.co.neroland.nerofactions.registry.NeroFactionsMenus.CONTRACT_BOARD.get(),
                    za.co.neroland.nerofactions.client.ContractBoardScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(
                    za.co.neroland.nerofactions.registry.NeroFactionsMenus.REGISTRY.get(),
                    za.co.neroland.nerofactions.client.RegistryScreen::new);
        }));
        *///?}
        //? if >=26.4 {
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterHudLayersEvent event) ->
                event.registerAboveAll(SectorPanel.ID, graphics -> SectorPanel.render(graphics)));
        //?} else if >=1.20.5 {
        /*modBus.addListener((net.neoforged.neoforge.client.event.RegisterGuiLayersEvent event) ->
                event.registerAboveAll(SectorPanel.ID, (graphics, delta) -> SectorPanel.render(graphics)));
        *///?} else {
        /*modBus.addListener((net.neoforged.neoforge.client.event.RegisterGuiOverlaysEvent event) ->
                event.registerAboveAll(SectorPanel.ID.getPath(),
                        (gui, graphics, partialTick, width, height) -> SectorPanel.render(graphics)));
        *///?}
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) ->
                FactionsNetwork.clearClientCaches());
    }
    //? if >=26.4 {
    private static void onRegisterClient(net.neoforged.neoforge.registries.RegisterEvent event) {
        event.register(net.minecraft.client.core.registries.ClientRegistries.ENTITY_RENDERER, helper -> {
            entityRenderer(helper, NeroFactionsEntities.ENVOY.get(), OutpostRenderers.Envoy::new);
            entityRenderer(helper, NeroFactionsEntities.GUARD.get(), OutpostRenderers.Guard::new);
        });
        event.register(net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER, helper ->
                helper.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(
                        NeroFactionsBlocks.WAR_TABLE_ENTITY.get()),
                        (net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<
                                za.co.neroland.nerofactions.block.WarTableBlockEntity, WarTableRenderer.State>)
                                context -> new WarTableRenderer()));
        event.register(net.minecraft.client.core.registries.ClientRegistries.MENU_SCREEN, helper -> {
            screen(helper, za.co.neroland.nerofactions.registry.NeroFactionsMenus.CONTRACT_BOARD.get(),
                    za.co.neroland.nerofactions.client.ContractBoardScreen::new);
            screen(helper, za.co.neroland.nerofactions.registry.NeroFactionsMenus.REGISTRY.get(),
                    za.co.neroland.nerofactions.client.RegistryScreen::new);
        });
    }

    private static <T extends net.minecraft.world.entity.Entity> void entityRenderer(
            net.neoforged.neoforge.registries.RegisterEvent.RegisterHelper<
                    net.minecraft.client.renderer.entity.EntityRendererProvider<?>> helper,
            net.minecraft.world.entity.EntityType<? extends T> type,
            net.minecraft.client.renderer.entity.EntityRendererProvider<T> provider) {
        helper.register(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);
    }

    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>>
            void screen(net.neoforged.neoforge.registries.RegisterEvent.RegisterHelper<
                    net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<?, ?>> helper,
                    net.minecraft.world.inventory.MenuType<M> type,
                    net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<M, U> constructor) {
        helper.register(net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type), constructor);
    }
    //?}
}
