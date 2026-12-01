package za.co.neroland.nerofactions.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

import za.co.neroland.nerofactions.NeroFactionsCommon;
import za.co.neroland.nerolandcore.registry.RegistrationProvider;

/** NeoForge entry point for NeroFactions. */
@Mod(NeroFactionsCommon.MOD_ID)
public final class NeroFactionsNeoForge {

    public NeroFactionsNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        NeroFactionsCommon.LOGGER.info("[NeroFactions] NeoForge bootstrap");
        // Common init declares the payloads; the registration below consumes those declarations.
        NeroFactionsCommon.init();
        // Common init's registry step created deferred registers; hand them the mod event bus
        // (the NeroColonies pattern — Core's seam drives them from here).
        RegistrationProvider.attach(modEventBus);
        NeoForgeFactionsNetwork.register(modEventBus);
        NeoForgeFactionsEvents.register();
        //? if >=1.20.3 {
        modEventBus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(za.co.neroland.nerolandcore.platform.NeoForgeEnergyLookup.ENERGY,
                        za.co.neroland.nerofactions.registry.NeroFactionsBlocks.ATMOSPHERE_PROCESSOR_ENTITY.get(),
                        (processor, side) -> processor.sideConfig().energyView(side)));
        //?} else {
        /*// NeoForge 20.2: the Forge-style attach system (before the 20.3 capability rework).
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addGenericListener(
                net.minecraft.world.level.block.entity.BlockEntity.class,
                (net.neoforged.neoforge.event.AttachCapabilitiesEvent<net.minecraft.world.level.block.entity.BlockEntity> event) -> {
            if (event.getObject().getType()
                    == za.co.neroland.nerofactions.registry.NeroFactionsBlocks.ATMOSPHERE_PROCESSOR_ENTITY.get()) {
                var processor = (za.co.neroland.nerolandcore.machine.AbstractMachineBlockEntity) event.getObject();
                event.addCapability(new net.minecraft.resources.ResourceLocation(NeroFactionsCommon.MOD_ID, "energy"),
                        new net.neoforged.neoforge.common.capabilities.ICapabilityProvider() {
                    @Override
                    public <C> net.neoforged.neoforge.common.util.LazyOptional<C> getCapability(
                            net.neoforged.neoforge.common.capabilities.Capability<C> cap, net.minecraft.core.Direction side) {
                        if (cap != za.co.neroland.nerolandcore.platform.NeoForgeEnergyLookup.ENERGY) {
                            return net.neoforged.neoforge.common.util.LazyOptional.empty();
                        }
                        var view = processor.sideConfig().energyView(side);
                        return view == null ? net.neoforged.neoforge.common.util.LazyOptional.empty()
                                : net.neoforged.neoforge.common.util.LazyOptional.of(() -> view).cast();
                    }
                });
            }
        });
        *///?}
        if (za.co.neroland.nerofactions.platform.Services.PLATFORM.isClient()) {
            NeoForgeFactionsClient.init(modEventBus);
        }
    }
}
