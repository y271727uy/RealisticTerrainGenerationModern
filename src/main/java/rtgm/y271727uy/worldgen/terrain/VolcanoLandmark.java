package rtgm.y271727uy.worldgen.terrain;

import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.noise.ContinentalNoise;
import rtgm.y271727uy.worldgen.noise.RwgLayoutConfig;
import rtgm.y271727uy.worldgen.noise.SimplexNoise;

/** RTGC's continent and island volcano cone, crater, vent, and magma chamber. */
public final class VolcanoLandmark {
    private static final int CACHE_SIZE = 256;
    private static final float CRATER_RADIUS = 26f;
    private static final float LAVA_FILL_RADIUS = 37.5f;
    private static final float RIM_RADIUS = 44f;
    private static final float SLOPE_WIDTH = 86f;
    private static final float CRATER_FLOOR_OFFSET = 4f;
    private static final float LAVA_LEVEL_OFFSET = 18f;
    private static final int CHAMBER_Y = 18;
    private static final int CHAMBER_RADIUS = 46;
    private static final int CHAMBER_HALF_HEIGHT = 10;
    private static final int SHELL = 3;
    private static final int VENT_RADIUS = 5;
    private static final int VENT_SHELL_RADIUS = 10;
    private final TerrainNoise world;
    private final Map<Long, Float> summitBases = new LinkedHashMap<>(CACHE_SIZE, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Float> entry) {
            return size() > CACHE_SIZE;
        }
    };

    public VolcanoLandmark(TerrainNoise world) {
        this.world = world;
    }

    Column sample(int x, int z, float underlying) {
        if (RwgLayoutConfig.averageLandmarksPerTypeAndContinent <= 0f) return null;
        var continents = world.layout().continents();
        int landX = RtgTerrainLayout.landmassX(x), landZ = RtgTerrainLayout.landmassZ(z);
        long vicinity = continents.getVolcanoVicinityCoordinates(landX, landZ);
        if (vicinity == Long.MIN_VALUE) return null;
        float base = baseHeight(continents, landX, landZ);
        if (Float.isNaN(base)) return null;

        float localX = ContinentalNoise.unpackVolcanoX(vicinity);
        float localZ = ContinentalNoise.unpackVolcanoY(vicinity);
        SimplexNoise perlin = world.simplexInstance(0);
        float distance = (float) Math.sqrt((double) localX * localX + (double) localZ * localZ);
        distance += perlin.noise2f(localX / 18f, localZ / 18f) * 3f;
        float height = coneHeight(perlin, localX, localZ, distance, base, underlying);
        float horizontalSquared = localX * localX + localZ * localZ;
        boolean lavaBasin = distance < LAVA_FILL_RADIUS;
        int ashDepth = 0;
        if (continents.getVolcanoCoordinates(landX, landZ) != Long.MIN_VALUE) {
            int added = (int) height - (int) underlying;
            float ashBlend = clamp01((added - 1f) / 4f);
            float ashNoise = clamp01(0.5f + perlin.noise2f(x / 12f, z / 12f) * 0.5f);
            if (lavaBasin || added >= 5 || added > 0 && ashBlend > ashNoise) {
                ashDepth = lavaBasin ? 6 : Math.min(127, added);
            }
        }
        int lavaY = lavaBasin ? Math.min(254, Math.round(base + LAVA_LEVEL_OFFSET)) : Integer.MIN_VALUE;
        int ventTop = Math.min(254, Math.round(base + CRATER_FLOOR_OFFSET));
        return new Column(height, ashDepth, lavaY, ventTop, horizontalSquared);
    }

    private float baseHeight(ContinentalNoise continents, int landX, int landZ) {
        long key = continents.getVolcanoSeedKey(landX, landZ);
        synchronized (summitBases) {
            return summitBases.computeIfAbsent(key, ignored -> calculateBase(continents, landX, landZ));
        }
    }

    private float calculateBase(ContinentalNoise continents, int landX, int landZ) {
        long centre = continents.getVolcanoCenterCoordinates(landX, landZ);
        if (centre == Long.MIN_VALUE) return Float.NaN;
        int x = (int) (centre >> 32) - RwgLayoutConfig.landmassOffsetX;
        int z = (int) centre - RwgLayoutConfig.landmassOffsetZ;
        if (hasNearbyRiver(x, z)) return Float.NaN;
        var layout = world.layout();
        var rivers = world.rivers();
        int climate = layout.getClimateAt(x, z);
        RealisticBiome profile = continents.isIslandVolcano(landX, landZ)
                ? layout.selectIslandBiome(1, climate, x, z) : layout.getLandBiomeAt(x, z, climate);
        if (profile == null) profile = layout.getLandBiomeAt(x, z, climate);
        float river = rivers.rawStrength(x, z);
        float ocean = RtgTerrainLayout.getTerrainOceanValue(layout.getContinentValue(x, z));
        float base = rivers.carve(x, z, river, profile.height(world, x, z, 1f, river + 1f, ocean));
        return base + rimOffset(base) + 2f <= 250f ? base : Float.NaN;
    }

    private boolean hasNearbyRiver(int x, int z) {
        int radius = (int) Math.ceil(ContinentalNoise.VOLCANO_ISLAND_RADIUS);
        for (int dx = -radius; dx <= radius; dx += 16) for (int dz = -radius; dz <= radius; dz += 16) {
            if (dx * dx + dz * dz <= radius * radius && world.rivers().rawStrength(x + dx, z + dz) < 0f) return true;
        }
        return false;
    }

    private static float coneHeight(SimplexNoise perlin, float x, float z, float distance, float base, float underlying) {
        float foot = smoothstep((distance - RIM_RADIUS) / SLOPE_WIDTH);
        float localBase = base + (underlying - base) * foot;
        float rim = rimOffset(base);
        float height;
        if (distance < CRATER_RADIUS) {
            height = localBase + CRATER_FLOOR_OFFSET + perlin.noise2f(x / 9f, z / 9f) * 1.5f;
        } else if (distance < RIM_RADIUS) {
            float rise = (distance - CRATER_RADIUS) / (RIM_RADIUS - CRATER_RADIUS);
            height = localBase + CRATER_FLOOR_OFFSET + rise * (rim - CRATER_FLOOR_OFFSET);
        } else {
            height = localBase + Math.max(0f, 1f - (distance - RIM_RADIUS) / SLOPE_WIDTH) * rim;
        }
        float cone = height + perlin.noise2f(x / 24f, z / 24f) * 2f * (1f - foot);
        float blend = smoothstep((distance - LAVA_FILL_RADIUS) / (70f - LAVA_FILL_RADIUS));
        return cone + Math.max(0f, underlying - cone) * blend;
    }

    private static float rimOffset(float base) {
        return Math.max(40f, Math.min(60f, 44f + (base - 63f) * 0.2f));
    }

    private static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }

    private static float smoothstep(float value) {
        value = clamp01(value);
        return value * value * (3f - 2f * value);
    }

    public void generateMagma(ChunkAccess chunk) {
        int originX = chunk.getPos().getMinBlockX(), originZ = chunk.getPos().getMinBlockZ();
        var columns = world.columns(originX, originZ);
        var lava = Blocks.LAVA.defaultBlockState();
        var shell = Blocks.OBSIDIAN.defaultBlockState();
        var pos = new BlockPos.MutableBlockPos();
        int outerRadius = CHAMBER_RADIUS + SHELL, outerHalfHeight = CHAMBER_HALF_HEIGHT + SHELL;
        int bottom = Math.max(chunk.getMinBuildHeight(), CHAMBER_Y - outerHalfHeight);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            Column volcano = columns.volcano(x, z);
            if (volcano == null || volcano.horizontalSquared() > outerRadius * outerRadius) continue;
            int top = Math.min(chunk.getMaxBuildHeight() - 1, volcano.ventTop());
            for (int y = bottom; y <= top; y++) {
                int dy = y - CHAMBER_Y;
                double outer = volcano.horizontalSquared() / (double) (outerRadius * outerRadius)
                        + dy * dy / (double) (outerHalfHeight * outerHalfHeight);
                boolean ventShell = dy >= 0 && volcano.horizontalSquared() <= VENT_SHELL_RADIUS * VENT_SHELL_RADIUS;
                if (outer > 1D && !ventShell) continue;
                double inner = volcano.horizontalSquared() / (double) (CHAMBER_RADIUS * CHAMBER_RADIUS)
                        + dy * dy / (double) (CHAMBER_HALF_HEIGHT * CHAMBER_HALF_HEIGHT);
                boolean vent = dy >= 0 && volcano.horizontalSquared() <= VENT_RADIUS * VENT_RADIUS;
                pos.set(originX + x, y, originZ + z);
                var block = inner <= 1D || vent ? lava : shell;
                if (chunk.getBlockState(pos) == block) continue;
                chunk.setBlockState(pos, block, false);
                if (block == lava) chunk.markPosForPostprocessing(pos);
            }
        }
    }

    public record Column(float height, int ashDepth, int lavaY, int ventTop, float horizontalSquared) {}
}
