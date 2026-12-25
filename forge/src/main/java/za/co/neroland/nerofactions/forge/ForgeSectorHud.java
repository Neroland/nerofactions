package za.co.neroland.nerofactions.forge;

//? if >=1.20.5 {
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
//?}
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import za.co.neroland.nerofactions.client.SectorPanel;

// The sector panel's HUD layer. Only this class names Forge's overlay event (checked first by the setup).
final class ForgeSectorHud {

    //? if >=1.20.5 {
    static final String EVENT_CLASS = "net.minecraftforge.client.event.AddGuiOverlayLayersEvent";
    //?} else {
    /*// Before 1.20.5 a HUD overlay is registered through RegisterGuiOverlaysEvent.
    static final String EVENT_CLASS = "net.minecraftforge.client.event.RegisterGuiOverlaysEvent";
    *///?}

    private ForgeSectorHud() {
    }

    static void register(FMLJavaModLoadingContext context) {
        //? if >=1.21.9 {
        AddGuiOverlayLayersEvent.BUS.addListener(event -> event.getLayeredDraw().add(SectorPanel.ID,
                (graphics, delta) -> SectorPanel.render(graphics)));
        //?} else if >=1.21.6 {
        /*// Before 1.21.9 the overlay-layer event is on the mod bus group.
        AddGuiOverlayLayersEvent.getBus(context.getModBusGroup()).addListener(event -> event.getLayeredDraw()
                .add(SectorPanel.ID, (graphics, delta) -> SectorPanel.render(graphics)));
        *///?} else if >=1.20.5 {
        /*context.getModEventBus().addListener((AddGuiOverlayLayersEvent event) -> event.getLayeredDraw()
                .add(SectorPanel.ID, (graphics, delta) -> SectorPanel.render(graphics)));
        *///?} else {
        /*context.getModEventBus().addListener((net.minecraftforge.client.event.RegisterGuiOverlaysEvent event) ->
                event.registerAboveAll(SectorPanel.ID.getPath(),
                        (gui, graphics, partialTick, width, height) -> SectorPanel.render(graphics)));
        *///?}
    }
}
