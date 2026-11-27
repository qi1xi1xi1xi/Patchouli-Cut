package com.hexbooklink;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Hex Book Link: shows a Patchouli book page as a tooltip, and makes Ctrl lookup on a pattern open it.
 *
 * <p>Two client features share one page resolution:
 *
 * <ul>
 *   <li>holding <b>Alt</b> while hovering an item that a book documents replaces the item tooltip with a
 *       rendering of that book page;</li>
 *   <li>holding <b>Ctrl</b> on a pattern shown in chat opens that pattern's page instead of the scroll
 *       item's entry.</li>
 * </ul>
 *
 * <p>Hex Casting is an optional dependency: {@link HexBridge} only reaches into it when the mod is
 * loaded, and without it the Alt tooltip still works for any item that has a book entry.
 */
@Mod(HexBookLink.MODID)
public final class HexBookLink {
    public static final String MODID = "hexbooklink";

    private static final Logger LOGGER = LogUtils.getLogger();

    public HexBookLink() {
        LOGGER.info("[hexbooklink] loaded: Alt hover shows a book page, Ctrl lookup opens a pattern page");
    }
}
