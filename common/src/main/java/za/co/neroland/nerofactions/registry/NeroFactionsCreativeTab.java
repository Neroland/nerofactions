package za.co.neroland.nerofactions.registry;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerofactions.NeroFactionsCommon;

/**
 * NeroFactions' own creative tab, registered cross-loader via Core's {@link RegistrationProvider}
 * over the vanilla {@code CREATIVE_MODE_TAB} registry. Every Nero mod has its own tab; Core's
 * "Neroland" tab holds only Core's items.
 */
public final class NeroFactionsCreativeTab {

    public static final RegistrationProvider<CreativeModeTab> TABS =
            RegistrationProvider.get(Registries.CREATIVE_MODE_TAB, NeroFactionsCommon.MOD_ID);

    // NOTE: vanilla CreativeModeTab.builder takes (Row, column); the no-arg overload and
    // withTabsBefore/After are NeoForge-only extensions, so they are avoided here (common = raw vanilla).
    public static final RegistryEntry<CreativeModeTab> NEROFACTIONS = TABS.register("nerofactions",
            key -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("itemGroup.nerofactions"))
                    .icon(() -> {
                        ItemLike icon = resolve(NeroFactionsItems.TRADE_TERMINAL::get);
                        return icon != null ? new ItemStack(icon) : ItemStack.EMPTY;
                    })
                    .displayItems((params, output) -> NeroFactionsItems.creativeContents().forEach(entry -> {
                        ItemLike item = resolve(entry);
                        if (item != null) {
                            output.accept(item);
                        }
                    }))
                    .build());

    /** Logs the "unbound entry skipped" warning once per session, not once per item. */
    private static final AtomicBoolean UNBOUND_LOGGED = new AtomicBoolean();

    private NeroFactionsCreativeTab() {
    }

    /**
     * Resolves a tab entry, or returns {@code null} when its registry object is not bound. On Forge a client that
     * joins a server without NeroFactions has every NeroFactions id removed by registry sync, so the entry's
     * {@code get()} throws when the tab is built. Skip the entry instead of crashing the creative inventory.
     */
    private static @Nullable ItemLike resolve(Supplier<? extends ItemLike> supplier) {
        try {
            return supplier.get();
        } catch (RuntimeException e) {
            if (UNBOUND_LOGGED.compareAndSet(false, true)) {
                NeroFactionsCommon.LOGGER.warn("[NeroFactions] Skipping creative-tab entries that are not registered in"
                        + " this session (is the server running without NeroFactions?)");
            }
            return null;
        }
    }

    /** Force class-load so the static tab registration runs. Call after {@link NeroFactionsItems#init()}. */
    public static void init() {
    }
}
