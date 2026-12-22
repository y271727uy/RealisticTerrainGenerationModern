package rtgm.y271727uy.worldgen.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowyDirtBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import rtgm.y271727uy.worldgen.SnowSettings;
import rtgm.y271727uy.worldgen.TerrainNoise;

/** RTGC's final population pass for exposed source water and snow layers. */
public final class WorldgenFrost {
    private static final SimplexNoise TEMPERATURE_NOISE = new SimplexNoise(new LegacyRandomSource(1234L));
    private static final float FREEZE_THRESHOLD = 0.15f;

    private WorldgenFrost() {}

    static float temperature(float base, int x, int y, int z) {
        if (y <= 64) return base;
        float variation = (float) (TEMPERATURE_NOISE.getValue(x / 8f, z / 8f) * 4.0);
        return base - (variation + y - 64f) * 0.05f / 30f;
    }

    public static void decorate(WorldGenLevel level, TerrainNoise noise, ChunkPos chunk, SnowSettings settings) {
        var columns = noise.columns(chunk.getMinBlockX(), chunk.getMinBlockZ());
        var pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                var volcano = columns.volcano(x, z);
                if (volcano != null && volcano.ashDepth() > 0) continue;
                var landscape = noise.layout().profileAt(x, z);
                float host = landscape.temperature();
                // World#getBiome sees the repaired river; BiomeProvider#getBiome sees the land layout.
                float waterClimate = columns.riverBed(x, z) ? (host < FREEZE_THRESHOLD ? 0f : 0.5f) : host;
                int waterY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
                if (waterY >= level.getMinBuildHeight() && temperature(waterClimate, x, waterY, z) < FREEZE_THRESHOLD) {
                    pos.set(x, waterY, z);
                    var water = level.getBlockState(pos);
                    if (water.is(Blocks.WATER) && water.getFluidState().isSource()
                            && level.getBrightness(LightLayer.BLOCK, pos) < 10) {
                        level.setBlock(pos, Blocks.ICE.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }

                if (!settings.useSnowLayers() || !landscape.hasPrecipitation()) continue;
                // The legacy ground search ignores fluids and foliage. Both maps bound that search from above.
                int baseY = Math.min(level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z),
                        level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z));
                while (baseY > level.getMinBuildHeight()) {
                    var ground = level.getBlockState(pos.set(x, baseY - 1, z));
                    if (ground.blocksMotion() && !ground.is(BlockTags.LEAVES) && !ground.is(Blocks.SNOW)) break;
                    baseY--;
                }
                if (temperature(host, x, baseY, z) > settings.snowLayerTemp()) continue;
                int top = Math.min(level.getMaxBuildHeight() - 1, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
                for (int y = Math.min(baseY + 32, top); y >= baseY; y--) {
                    pos.set(x, y, z);
                    var snow = Blocks.SNOW.defaultBlockState();
                    if (!level.isEmptyBlock(pos) || !snow.canSurvive(level, pos)) continue;
                    level.setBlock(pos, snow, Block.UPDATE_CLIENTS);
                    var below = pos.below();
                    var ground = level.getBlockState(below);
                    if (ground.hasProperty(SnowyDirtBlock.SNOWY)) {
                        level.setBlock(below, ground.setValue(SnowyDirtBlock.SNOWY, true), Block.UPDATE_CLIENTS);
                    }
                    break;
                }
            }
        }
    }
}
