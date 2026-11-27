package com.hexbooklink;

import at.petrak.hexcasting.api.casting.PatternShapeMatch;
import at.petrak.hexcasting.api.casting.math.HexPattern;
import at.petrak.hexcasting.api.item.IotaHolderItem;
import at.petrak.hexcasting.common.casting.PatternRegistryManifest;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Reads a pattern iota out of an item and resolves the action it draws.
 *
 * <p>Loaded only when Hex Casting is present (see {@link HexBridge}), so its Hex classes never have to
 * exist for the rest of the addon.
 */
final class HexPatternAction {
    private static final String TYPE = "hexcasting:type";
    private static final String DATA = "hexcasting:data";
    private static final String PATTERN_TYPE = "hexcasting:pattern";
    /** Ancient (per-world pattern) scrolls record the action id here; the client may not know the shape. */
    private static final String OP_ID = "op_id";
    private static final int CACHE_LIMIT = 512;

    /** Tooltips are rebuilt every frame, so the registry match is memoised by the pattern's shape. */
    private static final Map<String, Optional<ResourceLocation>> CACHE = new HashMap<>();

    private HexPatternAction() {
    }

    static ResourceLocation actionOf(ItemStack stack) {
        // A scroll of a greater spell names its action directly ("hexcasting:flight"), because per-world
        // patterns are generated per save and the client only knows the shape after the server syncs it.
        ResourceLocation named = namedAction(stack);
        if (named != null) {
            return named;
        }
        CompoundTag tag = iotaTag(stack);
        if (tag == null || tag.isEmpty() || !PATTERN_TYPE.equals(tag.getString(TYPE))) {
            return null;
        }
        CompoundTag data = tag.getCompound(DATA);
        if (data.isEmpty() || !HexPattern.isPattern(data)) {
            return null;
        }
        HexPattern pattern;
        try {
            pattern = HexPattern.fromNBT(data);
        } catch (RuntimeException ex) {
            return null;
        }
        String key = pattern.toString();
        Optional<ResourceLocation> cached = CACHE.get(key);
        if (cached != null) {
            return cached.orElse(null);
        }
        ResourceLocation action = resolve(pattern);
        if (CACHE.size() >= CACHE_LIMIT) {
            CACHE.clear();
        }
        CACHE.put(key, Optional.ofNullable(action));
        return action;
    }

    private static ResourceLocation namedAction(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return null;
        }
        String opId = tag.getString(OP_ID);
        if (opId.isEmpty()) {
            return null;
        }
        try {
            return ResourceLocation.tryParse(opId);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private static ResourceLocation resolve(HexPattern pattern) {
        try {
            // The same lookup the chat name and the book's own pattern modules use, so it agrees with them.
            PatternShapeMatch match = PatternRegistryManifest.matchPattern(pattern, null);
            if (match instanceof PatternShapeMatch.Normal normal) {
                return normal.key.location();
            }
            if (match instanceof PatternShapeMatch.PerWorld perWorld && perWorld.certain) {
                return perWorld.key.location();
            }
        } catch (RuntimeException | LinkageError ignored) {
            // A per-world pattern the client has not been told about has no page of its own.
        }
        return null;
    }

    private static CompoundTag iotaTag(ItemStack stack) {
        if (stack.getItem() instanceof IotaHolderItem holder) {
            try {
                return holder.readIotaTag(stack);
            } catch (RuntimeException ex) {
                return null;
            }
        }
        return null;
    }
}
