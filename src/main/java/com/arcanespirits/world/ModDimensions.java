package com.arcanespirits.world;

import com.arcanespirits.ArcaneSpirits;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * The magic world: one big floating island (about 360 blocks across) above the void, centered on 0, 0.
 * Defined by data: dimension/magic_world.json, dimension_type/magic_world.json, worldgen/noise_settings/magic_world.json.
 */
public final class ModDimensions {
    public static final ResourceKey<Level> MAGIC_WORLD = ResourceKey.create(Registries.DIMENSION, ArcaneSpirits.id("magic_world"));

    /** Players who fall below this height in the magic world are sent back home. */
    public static final int FALL_OUT_Y = 0;

    public static boolean isMagicWorld(Level level) {
        return level.dimension() == MAGIC_WORLD;
    }

    private ModDimensions() {}
}
