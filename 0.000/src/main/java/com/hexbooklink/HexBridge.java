package com.hexbooklink;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

/**
 * The only door to Hex Casting.
 *
 * <p>Hex Casting is an optional dependency, so every reference to its classes lives in
 * {@link HexPatternAction}, a class that is only loaded when the mod is present. This bridge checks
 * {@code ModList} first; without Hex Casting it simply reports "no pattern" and the addon keeps working
 * for plain book items.
 */
public final class HexBridge {
    private static Boolean present;

    private HexBridge() {
    }

    public static boolean hexPresent() {
        if (present == null) {
            present = ModList.get().isLoaded("hexcasting");
        }
        return present;
    }

    /** The action a pattern-bearing stack resolves to, or {@code null} (also when Hex Casting is absent). */
    public static ResourceLocation actionOf(ItemStack stack) {
        if (!hexPresent()) {
            return null;
        }
        return HexPatternAction.actionOf(stack);
    }
}
