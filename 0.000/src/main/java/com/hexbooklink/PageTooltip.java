package com.hexbooklink;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/** Which page the Alt tooltip should show: resolved once, drawn by {@link PageTooltipComponent}. */
public record PageTooltip(ResourceLocation bookId, ResourceLocation entryId, int pageIndex)
        implements TooltipComponent {
}
