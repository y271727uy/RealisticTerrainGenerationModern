package rtgm.y271727uy.worldgen.terrain;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.noise.ContinentalNoise;
import rtgm.y271727uy.worldgen.noise.RwgCellNoise;
import rtgm.y271727uy.worldgen.noise.RwgLayoutConfig;
import rtgm.y271727uy.worldgen.noise.SimplexNoise;

/** The RTGC lava cave, with a lava lake, a branching tunnel network and a skylight. */
public final class LavaCaveLandmark {
    private static final int CACHE_SIZE = 256;
    private static final float MAIN_RADIUS = 88f;
    private static final float NETWORK_RADIUS = 320f;
    private static final float SURFACE_RADIUS = 65f;
    private static final float OPENING_RADIUS = 14f;
    private static final int CHAMBER_Y = 29;
    private static final int LAVA_LEVEL = 25;
    private final TerrainNoise world;
    private final SimplexNoise perlin;
    private final RwgCellNoise cell;
    private final Map<Long, Boolean> eligible = new LinkedHashMap<>(CACHE_SIZE, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Boolean> entry) {
            return size() > CACHE_SIZE;
        }
    };

    public LavaCaveLandmark(TerrainNoise world) {
        this.world = world;
        perlin = world.simplexInstance(0);
        cell = new RwgCellNoise(world.seed(), (short) 0);
    }

    Column sample(int x, int z) {
        if (RwgLayoutConfig.averageLandmarksPerTypeAndContinent <= 0f) return null;
        var continents = world.layout().continents();
        int landX = RtgTerrainLayout.landmassX(x), landZ = RtgTerrainLayout.landmassZ(z);
        long packed = continents.getLavaCaveCoordinates(landX, landZ);
        if (packed == Long.MIN_VALUE) return null;
        long key = continents.getLavaCaveSeedKey(landX, landZ);
        synchronized (eligible) {
            if (!eligible.computeIfAbsent(key, ignored -> startsAboveSeaLevel(continents, landX, landZ))) return null;
        }
        float localX = ContinentalNoise.unpackVolcanoX(packed);
        float localZ = ContinentalNoise.unpackVolcanoY(packed);
        float anchor = smoothstep((float) Math.sqrt(localX * localX + localZ * localZ) / 48f);
        float warpedX = localX + (perlin.noise2f((localX + 1300f) / 175f, (localZ - 700f) / 175f) * 34f
                + perlin.noise2f((localX - 170f) / 58f, (localZ + 290f) / 58f) * 14f) * anchor;
        float warpedZ = localZ + (perlin.noise2f((localX - 2100f) / 175f, (localZ + 1900f) / 175f) * 34f
                + perlin.noise2f((localX + 370f) / 58f, (localZ - 510f) / 58f) * 14f) * anchor;
        return new Column(warpedX, warpedZ, (float) Math.sqrt(warpedX * warpedX + warpedZ * warpedZ));
    }

    private boolean startsAboveSeaLevel(ContinentalNoise continents, int landX, int landZ) {
        long centre = continents.getLavaCaveCenterCoordinates(landX, landZ);
        if (centre == Long.MIN_VALUE) return false;
        int x = (int) (centre >> 32) - RwgLayoutConfig.landmassOffsetX;
        int z = (int) centre - RwgLayoutConfig.landmassOffsetZ;
        float river = 1f + world.rivers().strength(x, z);
        if (river < 0.5f) return false;
        var layout = world.layout();
        float ocean = RtgTerrainLayout.getTerrainOceanValue(layout.getContinentValue(x, z));
        return layout.profileAt(x, z).height(world, x, z, 1f, river, ocean) > 63f;
    }

    public void generate(ChunkAccess chunk) {
        int originX = chunk.getPos().getMinBlockX(), originZ = chunk.getPos().getMinBlockZ();
        var columns = world.columns(originX, originZ);
        double[] samples = new double[4];
        var pos = new BlockPos.MutableBlockPos();
        for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++) {
            Column column = columns.lavaCave(dx, dz);
            if (column == null || column.distance >= NETWORK_RADIUS) continue;
            carveColumn(chunk, pos.set(originX + dx, 0, originZ + dz), column, samples);
        }
    }

    private void carveColumn(ChunkAccess chunk, BlockPos.MutableBlockPos pos, Column column, double[] samples) {
        int worldX = pos.getX(), worldZ = pos.getZ();
        float x = column.x, z = column.z, distance = column.distance;
        boolean main = distance < MAIN_RADIUS;
        float networkX = x + perlin.noise2f((worldX + 1700f) / 130f, (worldZ - 900f) / 130f) * 24f;
        float networkZ = z + perlin.noise2f((worldX - 2300f) / 130f, (worldZ + 1100f) / 130f) * 24f;
        cell.sampleTwo2D(networkX / 108f, networkZ / 108f, 1D, samples);
        float edge = (float) (samples[2] - samples[0]) * 108f;
        float radius = 4f + smoothstep(1f - distance / NETWORK_RADIUS) * 19f;
        boolean tunnel = edge < radius;
        if (!main && !tunnel) return;

        int surface = Math.min(255, chunk.getMaxBuildHeight() - 1);
        while (surface > Math.max(1, chunk.getMinBuildHeight()) && chunk.getBlockState(pos.setY(surface)).isAir()) surface--;

        float centre = CHAMBER_Y + perlin.noise2f(worldX / 105f, worldZ / 105f) * 2.2f
                + perlin.noise2f(worldX / 41f, worldZ / 41f) * 1.1f;
        float horizontal = edge / radius;
        float channel = (float) Math.sqrt(Math.max(0f, 1f - horizontal * horizontal));
        float halfHeight = radius * channel;
        float tunnelFloor = Math.min(centre - halfHeight, LAVA_LEVEL - 2f);
        float tunnelCeiling = Math.max(centre + halfHeight, LAVA_LEVEL + 4f);
        float roughness = perlin.noise2f(worldX / 13f, worldZ / 13f) * 2.2f
                + perlin.noise2f(worldX / 37f, worldZ / 37f) * 2.8f;
        float floor = tunnelFloor;
        float ceiling = tunnelCeiling + roughness * 0.25f;
        if (main) {
            float radial = smootherstep(Math.min(1f, distance / MAIN_RADIUS));
            floor = 11f + radial * 21f + roughness * 0.3f;
            float noise = perlin.noise2f((worldX + 947f) / 8f, (worldZ - 613f) / 8f)
                    + perlin.noise2f(worldX / 21f, worldZ / 21f) * 0.35f;
            float stalactite = (float) Math.pow(Math.max(0f, noise - 0.48f), 2D) * 16f;
            ceiling = Math.min(45f + (1f - radial) * 29f + roughness, surface - 8f) - stalactite;
            if (tunnel) {
                float blend = smootherstep(channel);
                floor += (Math.min(floor, tunnelFloor) - floor) * blend;
                float roof = Math.min(tunnelCeiling + roughness * 0.25f, surface - 8f);
                ceiling += (Math.max(ceiling, roof) - ceiling) * blend;
            }
        }
        int bottom = Math.max(Math.max(5, chunk.getMinBuildHeight()), (int) Math.ceil(floor));
        int top = Math.min(Math.min(250, (int) Math.floor(ceiling)), surface - 2);
        if (top < bottom) return;

        for (int y = bottom; y <= top; y++) {
            BlockState state;
            if (main && boulder(x, z, y)) state = Blocks.OBSIDIAN.defaultBlockState();
            else state = y <= LAVA_LEVEL ? Blocks.LAVA.defaultBlockState() : Blocks.AIR.defaultBlockState();
            write(chunk, pos.setY(y), state);
        }

        paintCeiling(chunk, pos, main, distance, top, surface);
        if (distance < 28f && surface >= 63 && surface > top) {
            int height = Math.max(1, surface - top);
            for (int y = top + 1; y <= surface; y++) {
                float vertical = (y - top) / (float) height;
                float width = vertical < 0.58f
                        ? 28f + (8f - 28f) * smootherstep(vertical / 0.58f)
                        : 8f + (OPENING_RADIUS - 8f) * smootherstep((vertical - 0.58f) / 0.42f);
                if (distance < width) write(chunk, pos.setY(y), Blocks.AIR.defaultBlockState());
            }
        }
    }

    private void paintCeiling(ChunkAccess chunk, BlockPos.MutableBlockPos pos, boolean main, float distance,
                              int top, int surface) {
        if (chunk.getBlockState(pos.setY(top + 1)).getBlock() instanceof FallingBlock) {
            write(chunk, pos.setY(top), Blocks.STONE.defaultBlockState());
        }
        int x = pos.getX(), z = pos.getZ();
        float glow = perlin.noise2f((x - 823f) / 9f, (z + 521f) / 9f)
                + perlin.noise2f((x + 191f) / 24f, (z - 337f) / 24f) * 0.45f;
        boolean glowstone = main && distance < MAIN_RADIUS - 8f && glow > 0.68f;
        if (glowstone && top + 1 < surface) {
            write(chunk, pos.setY(top + 1), Blocks.GLOWSTONE.defaultBlockState());
        }
        float drip = perlin.noise2f((x + 411f) / 4f, (z - 733f) / 4f);
        if (!glowstone && (x & 1) == 0 && (z & 1) == 0 && Math.floorMod(coordinateHash(x, z), 10) == 0
                && drip > 0.18f && top + 2 < surface) {
            write(chunk, pos.setY(top + 1), Blocks.LAVA.defaultBlockState());
        }
    }

    private static void write(ChunkAccess chunk, BlockPos pos, BlockState state) {
        if (chunk.getBlockState(pos) == state) return;
        chunk.setBlockState(pos, state, false);
        if (state.is(Blocks.LAVA)) chunk.markPosForPostprocessing(pos);
    }

    private static boolean boulder(float x, float z, int y) {
        return ellipsoid(x + 19f, z - 7f, y - 26f, 7f, 6f) || ellipsoid(x - 14f, z + 18f, y - 25f, 6f, 5f)
                || ellipsoid(x - 27f, z - 11f, y - 24f, 5f, 6f) || ellipsoid(x + 5f, z + 25f, y - 25f, 4.5f, 5f);
    }

    private static boolean ellipsoid(float x, float z, float y, float radius, float height) {
        return (x * x + z * z) / (radius * radius) + y * y / (height * height) <= 1f;
    }

    private static int coordinateHash(int x, int z) {
        int hash = x * 0x1f1f1f1f ^ z * 0x45d9f3b;
        hash ^= hash >>> 16;
        hash *= 0x45d9f3b;
        return hash ^ hash >>> 16;
    }

    private static float smoothstep(float value) {
        value = Math.max(0f, Math.min(1f, value));
        return value * value * (3f - 2f * value);
    }

    private static float smootherstep(float value) {
        value = Math.max(0f, Math.min(1f, value));
        return value * value * value * (value * (value * 6f - 15f) + 10f);
    }

    public record Column(float x, float z, float distance) {
        float surfaceHeight(float underlying) {
            if (distance >= SURFACE_RADIUS || underlying < 63f) return underlying;
            float cone = smoothstep(1f - distance / SURFACE_RADIUS) * 20f;
            float vent = smoothstep(1f - distance / (OPENING_RADIUS + 4f));
            float rim = Math.max(0f, 1f - Math.abs(distance - (OPENING_RADIUS + 2f)) / 5f) * 2.5f;
            return underlying + cone * (1f - vent) + rim;
        }
    }
}
