package za.co.neroland.nerofactions.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerofactions.config.NeroFactionsConfig;
import za.co.neroland.nerofactions.network.SectorSnapshot;
import za.co.neroland.nerofactions.territory.Sector;
import za.co.neroland.nerofactions.territory.SectorRules;
import za.co.neroland.nerolandcore.client.notify.NeroNotifications;

/**
 * The sector panel: who holds the ground, how strong the player's own faction is on it, and what it does for them. It
 * shows for a while after entering a sector or a change in it, in the corner Core's notifications use, and those stack
 * below it. Client only.
 */
public final class SectorPanel {

    public static final Identifier ID = Identifier.parse("nerofactions:sector_panel");

    private static final int WIDTH = 132;
    private static final int MARGIN = 4;
    private static final int EFFECTS_BOTTOM = 52;
    private static final int LINE = 10;
    private static final int PANEL = 0xE60D1322;
    private static final int EDGE = 0xFF26344F;
    private static final int TEXT = 0xFFE6F2FF;
    private static final int SUBTLE = 0xFF93A4BF;
    private static final int GOOD = 0xFF6FE3A1;
    private static final int WARN = 0xFFF2C94C;

    private static NeroNotifications.Corner reservedCorner;
    private static int bottom;

    private SectorPanel() {
    }

    public static void render(GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        NeroNotifications.Corner corner = NeroNotifications.corner();
        if (corner != reservedCorner) {
            reservedCorner = corner;
            NeroNotifications.reserve(ID, corner, () -> bottom);
        }
        SectorSnapshot sector = FactionsClientState.sector();
        //? if >=26.2 {
        boolean hudHidden = mc.gui.hud.isHidden();
        //?} else {
        /*boolean hudHidden = mc.options.hideGui;
        *///?}
        if (!sector.known() || mc.player == null || hudHidden || !showing()) {
            bottom = 0;
            return;
        }
        boolean right = corner == NeroNotifications.Corner.TOP_RIGHT;
        int y = right && !mc.player.getActiveEffects().isEmpty() ? EFFECTS_BOTTOM : MARGIN;
        int x = right ? graphics.guiWidth() - MARGIN - WIDTH : MARGIN;
        boolean own = sector.own().present();
        Component effect = effect(sector);
        int height = 7 + 2 * LINE + (own ? LINE + 6 : 0) + (effect == null ? 0 : LINE);
        bottom = y + height;

        int colour = 0xFF000000 | (sector.holder().present() ? sector.holder().colour() : 0x8A98A8);
        graphics.fill(x, y, x + WIDTH, y + height, PANEL);
        graphics.fill(x, y, x + WIDTH, y + 1, EDGE);
        graphics.fill(x, y + height - 1, x + WIDTH, y + height, EDGE);
        graphics.fill(x + WIDTH - 1, y, x + WIDTH, y + height, EDGE);
        graphics.fill(x, y, x + 3, y + height, colour);
        Font font = mc.font;
        int tx = x + 8;
        int ty = y + 4;
        line(graphics, font, sector.holder().present() ? Component.literal(sector.holder().name())
                : Component.translatable("territory.nerofactions.nobody"), tx, ty, colour);
        ty += LINE;
        boolean contested = sector.status() == Sector.Status.CONTESTED;
        line(graphics, font, Component.translatable(sector.front() ? "hud.nerofactions.sector.front"
                : "hud.nerofactions.sector." + sector.status().name().toLowerCase(java.util.Locale.ROOT)), tx, ty,
                contested || sector.front() ? WARN : SUBTLE);
        ty += LINE;
        if (own) {
            line(graphics, font, Component.translatable("hud.nerofactions.sector.own", sector.own().name(),
                    sector.own().influence()), tx, ty, TEXT);
            ty += LINE;
            int room = WIDTH - 14;
            graphics.fill(tx, ty, tx + room, ty + 3, EDGE);
            graphics.fill(tx, ty, tx + room * sector.own().influence() / SectorRules.MAX, ty + 3,
                    0xFF000000 | sector.own().colour());
            // Where a faction starts to be able to hold a sector.
            int hold = tx + room * SectorRules.HOLD / SectorRules.MAX;
            graphics.fill(hold, ty - 1, hold + 1, ty + 4, TEXT);
            ty += 6;
        }
        if (effect != null) {
            line(graphics, font, effect, tx, ty, sector.homeGround() ? GOOD : WARN);
        }
    }

    private static boolean showing() {
        if (!NeroFactionsConfig.SECTOR_PANEL.get()) {
            return false;
        }
        long seconds = NeroFactionsConfig.SECTOR_PANEL_SECONDS.get();
        return seconds == 0 || System.nanoTime() - FactionsClientState.sectorSince() < seconds * 1_000_000_000L;
    }

    private static Component effect(SectorSnapshot sector) {
        return sector.homeGround() ? Component.translatable("hud.nerofactions.sector.home")
                : sector.surcharge() ? Component.translatable("hud.nerofactions.sector.surcharge") : null;
    }

    /** One line, cut to the panel's width. */
    private static void line(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int colour) {
        graphics.text(font, font.plainSubstrByWidth(text.getString(), WIDTH - 12), x, y, colour, false);
    }
}
