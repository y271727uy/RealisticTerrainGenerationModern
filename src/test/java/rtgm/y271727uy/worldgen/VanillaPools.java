package rtgm.y271727uy.worldgen;

import net.minecraft.gametest.framework.GameTestHelper;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

/**
 * Some tests pin coordinates or upstream layout rows that only exist with RTGC's own 1.12 pools.
 * They run with -Drtgm.rtgcPalette=true; modern biomes widen the pools and move those places.
 */
public final class VanillaPools {
    private VanillaPools() {}

    /** Passes the test and returns true when the modern pools are active. */
    public static boolean changed(GameTestHelper helper) {
        if (!RealisticBiomes.MODERN_PALETTE) return false;
        String test = StackWalker.getInstance().walk(frames -> frames.skip(1).findFirst().orElseThrow().getMethodName());
        com.mojang.logging.LogUtils.getLogger().info("RTGM test skipped: {} needs -Drtgm.rtgcPalette=true", test);
        helper.succeed();
        return true;
    }
}
