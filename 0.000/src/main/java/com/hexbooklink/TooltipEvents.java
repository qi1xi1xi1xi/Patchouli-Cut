package com.hexbooklink;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Registers the client renderer for {@link PageTooltip}.
 *
 * <p>Forge converts a common {@code TooltipComponent} into a client component through this registry, the
 * same route Hex Casting uses for its own pattern tooltip.
 */
@Mod.EventBusSubscriber(modid = HexBookLink.MODID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.MOD)
public final class TooltipEvents {
    private TooltipEvents() {
    }

    @SubscribeEvent
    public static void onRegisterTooltipFactories(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(PageTooltip.class, PageTooltipComponent::new);
    }
}
