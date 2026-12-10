package za.co.neroland.nerofactions.forge;

import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import za.co.neroland.nerofactions.client.OutpostRenderers;
import za.co.neroland.nerofactions.network.FactionsNetwork;
import za.co.neroland.nerofactions.registry.NeroFactionsEntities;

public final class ForgeFactionsClient {
    private ForgeFactionsClient() {
    }

    public static void init(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext context) {
        //? if >=26.4 {
        /*// 26.4: no renderer register event; renderers go into the client registry in client setup.
        *///?} else if >=1.21.9 {
        EntityRenderersEvent.RegisterRenderers.BUS.addListener(ForgeFactionsClient::renderers);
        //?} else if >=1.21.6 {
        /*EntityRenderersEvent.RegisterRenderers.getBus(context.getModBusGroup())
                .addListener(ForgeFactionsClient::renderers);
        *///?} else {
        /*context.getModEventBus().addListener(ForgeFactionsClient::renderers);
        *///?}
        //? if >=1.21.6 {
        net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent.getBus(context.getModBusGroup())
                .addListener(event -> event.enqueueWork(ForgeFactionsClient::screens));
        //?} else {
        /*context.getModEventBus().addListener((net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) ->
                event.enqueueWork(ForgeFactionsClient::screens));
        *///?}
        //? if >=1.21.6 {
        ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> FactionsNetwork.clearClientCaches());
        //?} else {
        /*net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (ClientPlayerNetworkEvent.LoggingOut event) -> FactionsNetwork.clearClientCaches());
        *///?}
    }

    //? if <26.4 {
    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(NeroFactionsEntities.ENVOY.get(), OutpostRenderers.Envoy::new);
        event.registerEntityRenderer(NeroFactionsEntities.GUARD.get(), OutpostRenderers.Guard::new);
    }
    //?}

    private static void screens() {
        //? if >=26.4 {
        /*entityRenderer(NeroFactionsEntities.ENVOY.get(), OutpostRenderers.Envoy::new);
        entityRenderer(NeroFactionsEntities.GUARD.get(), OutpostRenderers.Guard::new);
        screen(za.co.neroland.nerofactions.registry.NeroFactionsMenus.CONTRACT_BOARD.get(),
                za.co.neroland.nerofactions.client.ContractBoardScreen::new);
        screen(za.co.neroland.nerofactions.registry.NeroFactionsMenus.REGISTRY.get(),
                za.co.neroland.nerofactions.client.RegistryScreen::new);
        *///?} else {
        net.minecraft.client.gui.screens.MenuScreens.register(
                za.co.neroland.nerofactions.registry.NeroFactionsMenus.CONTRACT_BOARD.get(),
                za.co.neroland.nerofactions.client.ContractBoardScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(
                za.co.neroland.nerofactions.registry.NeroFactionsMenus.REGISTRY.get(),
                za.co.neroland.nerofactions.client.RegistryScreen::new);
        //?}
    }
    //? if >=26.4 {

    /*private static <T extends net.minecraft.world.entity.Entity> void entityRenderer(
            net.minecraft.world.entity.EntityType<? extends T> type,
            net.minecraft.client.renderer.entity.EntityRendererProvider<T> provider) {
        registerClient(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);
    }

    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>>
            void screen(net.minecraft.world.inventory.MenuType<? extends M> type,
                    net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<M, U> ctor) {
        registerClient(net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN,
                net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type), ctor);
    }

    // 26.4 keeps screens/renderers in client registries. Forge 26.4 freezes them before mods load and fires no
    // register event for them, so each registry is opened just long enough to add this mod's entries.
    @SuppressWarnings("unchecked")
    private static <T> void registerClient(net.minecraft.core.Registry<T> registry,
            net.minecraft.resources.Identifier id, T value) {
        net.minecraft.core.MappedRegistry<T> mapped = (net.minecraft.core.MappedRegistry<T>) registry;
        synchronized (mapped) {
            mapped.unfreeze();
            try {
                net.minecraft.core.Registry.register(mapped, id, value);
            } finally {
                mapped.freeze();
            }
        }
    }
    *///?}
}
