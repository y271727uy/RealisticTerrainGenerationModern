package rtgm.y271727uy.worldgen.terrain;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import rtgm.y271727uy.worldgen.TerrainNoise;

/** RTGC's river tunnels, junction chambers and skylights. */
public final class UndergroundRiver {
    public static final int WATER_LEVEL = 62;
    private static final int ROOF_RISE = 8;
    private static final int DRY_SAMPLE_STEP = 8;
    private static final float OVERHEAD_WIDTH = 24f;
    private static final float HOST_WIDTH = 0.40f;
    private static final float THICK_HOST_MIN = 0.28f;
    private static final float THIN_HOST_MIN = 0.10f;
    private static final float SKYLIGHT_MIN = 0.70f;
    private static final float SKYLIGHT_TAPER = 0.15f;

    private UndergroundRiver() {}

    public static void carve(ChunkAccess chunk, TerrainNoise noise) {
        int originX = chunk.getPos().getMinBlockX(), originZ = chunk.getPos().getMinBlockZ();
        var columns = noise.columns(originX, originZ);
        var rivers = noise.rivers();
        var cursor = new BlockPos.MutableBlockPos();
        var water = Blocks.WATER.defaultBlockState();
        var air = Blocks.AIR.defaultBlockState();
        for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++) {
            int x = originX + dx, z = originZ + dz;
            Section section = sectionAt(rivers, columns, x, z);
            if (section == null) continue;
            int minY = Math.max(section.floor(), chunk.getMinBuildHeight());
            int maxY = Math.min(section.top(), chunk.getMaxBuildHeight() - 1);
            for (int y = minY; y <= maxY; y++) {
                cursor.set(x, y, z);
                var block = y <= WATER_LEVEL ? water : air;
                if (chunk.getBlockState(cursor) == block) continue;
                chunk.setBlockState(cursor, block, false);
                if (block == water) chunk.markPosForPostprocessing(cursor);
            }
        }
    }

    public static Section sectionAt(RiverNetwork rivers, TerrainBlend.Columns columns, int x, int z) {
        if (rivers.strength(x, z) >= 0f) return null;
        float tunnel = rivers.tunnelStrength(x, z), junction = rivers.junctionStrength(x, z);
        if (tunnel <= 0f && junction <= 0f) return null;

        float chain = columns.chainHost(x, z);
        float roof = meanDryHeight(columns, x, z) - (WATER_LEVEL + ROOF_RISE);
        float thick = Math.max(chain, smoothstep((roof - 12f) / OVERHEAD_WIDTH));
        float host;
        if (thick > THICK_HOST_MIN) {
            host = smoothstep((thick - THICK_HOST_MIN) / HOST_WIDTH);
        } else {
            float thin = Math.max(chain, smoothstep((roof - 2f) / OVERHEAD_WIDTH));
            if (thin <= THIN_HOST_MIN || Math.max(tunnel, junction) < 0.60f) return null;
            host = smoothstep((thin - THIN_HOST_MIN) / HOST_WIDTH);
        }
        int surface = Math.min(255, (int) columns.height(x, z));
        return crossSection(surface, tunnel, junction, host);
    }

    static Section crossSection(int surface, float tunnel, float junction, float host) {
        float tunnelCurve = (float) Math.sqrt(tunnel) * host;
        int floor = WATER_LEVEL - Math.round(tunnelCurve * 4);
        int tunnelCeiling = WATER_LEVEL + Math.round(tunnelCurve * ROOF_RISE);
        int ceiling = tunnelCeiling;
        float chamber = junction * host * smoothstep((surface - 76f) / OVERHEAD_WIDTH);
        if (chamber > 0f) {
            float curve = (float) Math.sqrt(chamber);
            floor = Math.min(floor, 63 - Math.round(curve * 23));
            ceiling = Math.max(ceiling, 63 + Math.round(curve * 42));
            ceiling = Math.max(Math.min(ceiling, surface - 10), tunnelCeiling);
        }
        if (ceiling <= floor || floor >= surface) return null;

        int top = ceiling;
        if (chamber > SKYLIGHT_MIN && surface > ceiling) {
            int bottom = Math.max(ceiling + 1, WATER_LEVEL + 1);
            float span = Math.max(1, surface - bottom);
            for (int y = bottom; y <= surface; y++) {
                if (chamber >= SKYLIGHT_MIN + (y - bottom) / span * SKYLIGHT_TAPER) top = y;
            }
        }
        return new Section(floor, ceiling, top);
    }

    private static float meanDryHeight(TerrainBlend.Columns columns, int x, int z) {
        int localX = x & 15, localZ = z & 15;
        float sum = 0f;
        int samples = 0;
        for (int dx = -DRY_SAMPLE_STEP; dx <= DRY_SAMPLE_STEP; dx += DRY_SAMPLE_STEP) {
            if (localX + dx < 0 || localX + dx > 15) continue;
            for (int dz = -DRY_SAMPLE_STEP; dz <= DRY_SAMPLE_STEP; dz += DRY_SAMPLE_STEP) {
                if (localZ + dz < 0 || localZ + dz > 15) continue;
                sum += columns.dryHeight(x + dx, z + dz);
                samples++;
            }
        }
        float mean = sum / samples;
        return mean > 0f ? mean : columns.height(x, z);
    }

    private static float smoothstep(float value) {
        if (value <= 0f) return 0f;
        if (value >= 1f) return 1f;
        return value * value * (3f - 2f * value);
    }

    public record Section(int floor, int ceiling, int top) {}
}
