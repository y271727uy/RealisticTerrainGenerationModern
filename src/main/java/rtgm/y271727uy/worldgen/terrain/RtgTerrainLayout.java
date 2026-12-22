package rtgm.y271727uy.worldgen.terrain;

import java.util.List;
import rtgm.y271727uy.worldgen.noise.*;
import rtgm.y271727uy.worldgen.biome.Climate;
import rtgm.y271727uy.worldgen.biome.Placement;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;
import static rtgm.y271727uy.worldgen.biome.RealisticBiomes.*;

/** Port of RTGC RtgBiomeLayout selection methods; numeric constants and operation order retained. */
public final class RtgTerrainLayout {
    private static final float SHALLOW_OCEAN_WIDTH = 300f;
    private static final float CLIMATE_WARP_SCALE_MULTIPLIER = .4f;
    private static final float CLIMATE_WARP_STRENGTH_MULTIPLIER = .8f;
    private static final float BIOME_WARP_SCALE_MULTIPLIER = .4f;
    private static final float BIOME_WARP_STRENGTH_MULTIPLIER = .175f;
    private static final float SNOW_CLIMATE_LIMIT = .16875f;
    private static final float COLD_CLIMATE_LIMIT = .545f;
    private static final float HOT_CLIMATE_LIMIT = .78f;
    private static final double CLIMATE_BORDER_DISTANCE_DIFFERENCE = 288D;
    private static final float LITTORAL_WIDTH = 432f;
    private static final double SMALL_BIOME_RADIUS = 75D;
    private static final float COAST_WIDTH = 24f;
    private static final double CLIMATE_SHIFT = 4000D;
    private final List<RealisticBiome>[] core = newListArray();
    private final List<RealisticBiome>[] border = newListArray();
    private final List<RealisticBiome>[] coldBorder = newListArray();
    private final List<RealisticBiome>[] hotBorder = newListArray();
    private final List<RealisticBiome>[] veryColdBorder = newListArray();
    private final List<RealisticBiome>[] veryHotBorder = newListArray();
    private final List<RealisticBiome>[] littoral = newListArray();
    private final List<RealisticBiome>[] small = newListArray();
    private final List<RealisticBiome>[] island = newListArray();
    private final List<RealisticBiome>[] smallIsland = newListArray();
    private final List<RealisticBiome>[] largeIsland = newListArray();

    private final PerlinNoise perlin;
    private final PerlinNoise climateWarp;
    private final RwgCellNoise biomecell;
    private final PoissonPointNoise smallBiomePoints;
    private final ContinentalNoise continents;
    private final float climateWidth = 1400f;
    private final float biomeWidth = 500f;
    private final List<RealisticBiome>[] oceanDeep = withExtras(Placement.DEEP_OCEAN,DEEP_FROZEN_OCEAN,DEEP_COLD_OCEAN,DEEP_OCEAN,DEEP_LUKEWARM_OCEAN);
    private final List<RealisticBiome>[] oceanShallow = withExtras(Placement.OCEAN,FROZEN_OCEAN,temperateOcean(),LUKEWARM_OCEAN,WARM_OCEAN);
    private final List<RealisticBiome>[] beaches = withExtras(Placement.COAST,SNOWY_BEACH,BEACH,BEACH,BEACH);
    private final RealisticBiome oceanShallowKelp = COLD_OCEAN;
    private final RealisticBiome oceanShallowCoral = WARM_OCEAN;

    public RtgTerrainLayout(long seed) {
        // Seas that lost every member take those of the nearest climate, then those of the other depth.
        borrowNearest(oceanShallow);
        borrowNearest(oceanDeep);
        for (int climate = 0; climate < oceanDeep.length; climate++) {
            if (oceanShallow[climate].isEmpty()) oceanShallow[climate] = oceanDeep[climate];
            if (oceanDeep[climate].isEmpty()) oceanDeep[climate] = oceanShallow[climate];
        }
        perlin = new PerlinNoise(seed);
        climateWarp = new PerlinNoise(seed ^ 0xBB67AE8584CAA73BL);
        biomecell = new RwgCellNoise(seed, (short)0);
        smallBiomePoints = new PoissonPointNoise(seed ^ 0x510E527FADE682D1L, 1020D, 4);
        continents = new ContinentalNoise(seed ^ 0x6A09E667F3BCC909L);
        for (Climate climate : Climate.values()) {
            int index = climate.ordinal();
            core[index] = RealisticBiomes.pool(climate, Placement.CORE);
            border[index] = RealisticBiomes.pool(climate, Placement.BORDER);
            coldBorder[index] = RealisticBiomes.pool(climate, Placement.COLD_BORDER);
            hotBorder[index] = RealisticBiomes.pool(climate, Placement.HOT_BORDER);
            veryColdBorder[index] = RealisticBiomes.pool(climate, Placement.VERY_COLD_BORDER);
            veryHotBorder[index] = RealisticBiomes.pool(climate, Placement.VERY_HOT_BORDER);
            littoral[index] = RealisticBiomes.pool(climate, Placement.LITTORAL);
            small[index] = RealisticBiomes.pool(climate, Placement.SMALL);
            island[index] = RealisticBiomes.pool(climate, Placement.ISLAND);
            smallIsland[index] = RealisticBiomes.pool(climate, Placement.SMALL_ISLAND);
            largeIsland[index] = RealisticBiomes.pool(climate, Placement.LARGE_ISLAND);
        }
    }

    public ContinentalNoise continents() { return continents; }

    public RealisticBiome profileAt(int x, int z) {
        RealisticBiome result = computeBiomeDataAt(x, z);
        if (result == null) throw new IllegalStateException("Missing RTGM climate palette at " + x + "," + z);
        return result;
    }

    @SuppressWarnings("unchecked")
    private static List<RealisticBiome>[] newListArray() { return new List[4]; }

    /** An empty list means that the user excluded the default and nothing else belongs there. */
    private static List<RealisticBiome>[] withExtras(Placement placement, RealisticBiome... defaults) {
        List<RealisticBiome>[] result = newListArray();
        for (Climate climate : Climate.values()) {
            List<RealisticBiome> extras = RealisticBiomes.pool(climate, placement);
            List<RealisticBiome> members = new java.util.ArrayList<>(extras);
            // A written landscape was chosen to replace the default; automatic ones only share with it.
            if (extras.stream().allMatch(rtgm.y271727uy.worldgen.compat.AutoLandscape.class::isInstance)) {
                if (available(defaults[climate.ordinal()])) members.add(0, defaults[climate.ordinal()]);
            }
            result[climate.ordinal()] = members;
        }
        return result;
    }

    private static void borrowNearest(List<RealisticBiome>[] seas) {
        List<RealisticBiome>[] original = seas.clone();
        for (int climate = 0; climate < seas.length; climate++) {
            for (int distance = 1; distance < seas.length && seas[climate].isEmpty(); distance++) {
                if (climate >= distance) seas[climate] = original[climate - distance];
                if (seas[climate].isEmpty() && climate + distance < seas.length) seas[climate] = original[climate + distance];
            }
        }
    }

    /** A sea or beach pool; RTGC itself has one member per climate. */
    private RealisticBiome selectShared(List<RealisticBiome> members, int x, int z) {
        return members.size() == 1 ? members.get(0) : selectBiome(members, members.size(), biomeX(x), biomeZ(z));
    }

    private RealisticBiome coast(RealisticBiome land, int climate, int x, int z) {
        if (land != null && land.rockyCoast() && stonyShore() != null) return stonyShore();
        boolean frozen = land != null && land.temperature() < 0.15f;
        // A mild biome inside the snow band still has a sand beach.
        int band = frozen ? 0 : Math.max(1, climate - 1);
        // Without a beach the land itself meets the sea.
        return beaches[band].isEmpty() ? land : selectShared(beaches[band], x, z);
    }

    private static RealisticBiome firstNonNull(final List<RealisticBiome> biomes, final int from) {
        final int n = biomes.size();
        if (n == 0) {
            return null;
        }
        final int start = from < 0 ? 0 : from >= n ? n - 1 : from;
        for (int step = 0; step < n; step++) {
            final RealisticBiome candidate = biomes.get((start + step) % n);
            if (candidate != null) {
                return candidate;
            }
        }
        return null;
    }

    public static float getTerrainOceanValue(final float continent) {
        return Math.max(0f, Math.min(2f, 1f + continent / 100f));
    }

    static int landmassX(final int x) {
        return x + RwgLayoutConfig.landmassOffsetX;
    }

    static int landmassZ(final int z) {
        return z + RwgLayoutConfig.landmassOffsetZ;
    }

    static int biomeX(final int x) {
        return x + RwgLayoutConfig.biomeOffsetX;
    }

    static int biomeZ(final int z) {
        return z + RwgLayoutConfig.biomeOffsetZ;
    }

    public int getClimateAt(final int x, final int y) {
        return getClimateFromValue(getClimateValue(x, y));
    }

    public int getClimateFromValue(final float climate) {
        return climate < SNOW_CLIMATE_LIMIT ? 1
                : climate < COLD_CLIMATE_LIMIT ? 2
                : climate < HOT_CLIMATE_LIMIT ? 3 : 4;
    }

    public float getClimateValue(final int x, final int y) {
        final double[] warped = new double[2];
        warpClimateCoordinates(biomeX(x), biomeZ(y), warped);
        return (biomecell.noise((warped[0] + CLIMATE_SHIFT) / climateWidth, warped[1] / climateWidth, 1D) * .5f) + .5f;
    }

    private void warpClimateCoordinates(final int x, final int y, final double[] output) {
        final float scale = climateWidth * CLIMATE_WARP_SCALE_MULTIPLIER;
        final float strength = climateWidth * CLIMATE_WARP_STRENGTH_MULTIPLIER;
        output[0] = x + climateWarp.noise2(x / scale, y / scale) * strength;
        output[1] = y + climateWarp.noise2((x + 1731f) / scale, (y - 2459f) / scale) * strength;
    }

    private RealisticBiome selectBiome(final List<RealisticBiome> biomes, final int length,
                                        final int x, final int y) {
        if (length <= 0) {
            return null;
        }
        float value = sampleBiomeSelector(x, y);
        value = value < 0f ? 0f : value >= .9999999f ? .9999999f : value;
        return firstNonNull(biomes, (int) (value * length));
    }

    private float sampleBiomeSelector(final int x, final int y) {
        final float scale = biomeWidth * BIOME_WARP_SCALE_MULTIPLIER;
        final float strength = biomeWidth * BIOME_WARP_STRENGTH_MULTIPLIER;
        final float warpedX = x + climateWarp.noise2((x - 8191f) / scale, (y + 3137f) / scale) * strength;
        final float warpedY = y + climateWarp.noise2((x + 5171f) / scale, (y - 6971f) / scale) * strength;
        return (biomecell.noise(warpedX / biomeWidth, warpedY / biomeWidth, 1D) * .5f) + .5f;
    }

    private RealisticBiome selectCombinedBiome(final List<RealisticBiome> shared,
                                                final List<RealisticBiome> directional,
                                                final int x, final int y) {
        final int length = shared.size() + directional.size();
        if (length <= 0) {
            return null;
        }
        float value = sampleBiomeSelector(x, y);
        value = Math.max(0f, Math.min(.9999999f, value));
        final int index = (int) (value * length);
        final RealisticBiome picked = index < shared.size()
                ? firstNonNull(shared, index)
                : firstNonNull(directional, index - shared.size());
        if (picked != null) {
            return picked;
        }
        final RealisticBiome fromShared = firstNonNull(shared, 0);
        return fromShared != null ? fromShared : firstNonNull(directional, 0);
    }

    public RealisticBiome getLandBiomeAt(final int x, final int z) {
        return getLandBiomeAt(x, z, getClimateAt(x, z));
    }

    public RealisticBiome getLandBiomeAt(final int par1In, final int par2In, final int climate) {

        final int par1 = biomeX(par1In);
        final int par2 = biomeZ(par2In);
        final int climateIndex = climate - 1;

        // ---- 小型群系：优先于一切，选择点用泊松特征点本身（整片圆盘内恒定）----
        final List<RealisticBiome> smallPool = small[climateIndex];
        if (!smallPool.isEmpty()) {
            final double[] point = new double[5];
            smallBiomePoints.sample(par1, par2, point);
            if (point[0] < SMALL_BIOME_RADIUS) {
                return selectBiome(smallPool, smallPool.size(), (int) point[3], (int) point[4]);
            }
        }

        // ---- 气候边界判定 ----
        final double[] warped = new double[2];
        final double[] climatePoints = new double[4];
        warpClimateCoordinates(par1, par2, warped);
        biomecell.sampleTwo2D((warped[0] + CLIMATE_SHIFT) / climateWidth, warped[1] / climateWidth, 1D, climatePoints);

        final int neighborClimate = getClimateFromValue((float) (climatePoints[3] * .5D + .5D));
        final boolean climateBorder = neighborClimate != climate
                && (climatePoints[2] - climatePoints[0]) * climateWidth < CLIMATE_BORDER_DISTANCE_DIFFERENCE;

        if (climateBorder) {
            final int borderDirection = neighborClimate < climate ? -1 : 1;
            final boolean extreme = Math.abs(neighborClimate - climate) > 1;

            if (extreme) {
                final List<RealisticBiome> extremeDirectional = borderDirection < 0
                        ? veryColdBorder[climateIndex]
                        : veryHotBorder[climateIndex];
                if (!extremeDirectional.isEmpty()) {
                    return selectBiome(extremeDirectional, extremeDirectional.size(), par1, par2);
                }
                // 极端池为空时不返回，继续走下面的普通边界选择
            }

            final List<RealisticBiome> directional = borderDirection < 0
                    ? coldBorder[climateIndex]
                    : hotBorder[climateIndex];
            final List<RealisticBiome> shared = border[climateIndex];
            if (!shared.isEmpty() || !directional.isEmpty()) {
                return selectCombinedBiome(shared, directional, par1, par2);
            }
        }

        return selectBiome(core[climateIndex], core[climateIndex].size(), par1, par2);
    }

    public RealisticBiome selectIslandBiome(final int tier, final int climate,
                                             final int seedX, final int seedY) {
        final List<RealisticBiome> sized = tier == 0
                ? smallIsland[climate - 1]
                : largeIsland[climate - 1];
        final List<RealisticBiome> general = island[climate - 1];
        if (general.isEmpty() && sized.isEmpty()) {
            // C3 适配：rtgc 没有 RWG 的岛屿成员，退回本气候核心池，避免回落到原版 GenLayer
            final List<RealisticBiome> fallback = core[climate - 1];
            return fallback.isEmpty()
                    ? null
                    : selectBiome(fallback, fallback.size(), biomeX(seedX), biomeZ(seedY));
        }
        return selectCombinedBiome(general, sized, biomeX(seedX), biomeZ(seedY));
    }

    public RealisticBiome getOceanBiome(final float continent, final int climate,
                                         final int x, final int y) {
        if (climate < 1 || climate > 4) {
            return null;
        }
        if (continent < -SHALLOW_OCEAN_WIDTH) {
            return selectShared(oceanDeep[climate - 1], x, y);
        }
        final int bx = biomeX(x);
        final int bz = biomeZ(y);
        final float patch = perlin.noise2(bx / 180f, bz / 180f) * .7f + perlin.noise2(bx / 55f, bz / 55f) * .3f;
        if ((climate == 1 || climate == 2) && continent < -90f && patch > 0f) {
            return (climate == 1 || !MODERN_PALETTE) && available(oceanShallowKelp) ? oceanShallowKelp : selectShared(oceanShallow[climate - 1], x, y);
        }
        if ((climate == 3 || climate == 4) && continent < -20f && continent > -150f && patch > .07f && available(oceanShallowCoral)) {
            return oceanShallowCoral;
        }
        return selectShared(oceanShallow[climate - 1], x, y);
    }

    public float getContinentValue(final int x, final int y) {
        return continents.getValue(landmassX(x), landmassZ(y));
    }

    private RealisticBiome computeBiomeDataAt(final int x, final int z) {

        final float continent = getContinentValue(x, z);
        final int climate = getClimateAt(x, z);

        if (continent < 0f) {
            return getOceanBiome(continent, climate, x, z);
        }

        boolean islandSelected = false;
        RealisticBiome out = null;

        final int islandTier = continents.getIslandSizeTier(landmassX(x), landmassZ(z));
        if (islandTier >= 0) {
            final long seedCoordinates = continents.getIslandSeedCoordinates(landmassX(x), landmassZ(z));
            final int seedX = (int) (seedCoordinates >> 32);
            final int seedY = (int) seedCoordinates;
            final int islandClimate = getClimateAt(seedX, seedY);
            out = selectIslandBiome(islandTier, islandClimate, seedX, seedY);
            if (out != null) {
                islandSelected = true;
            }
        }

        boolean littoralSelected = false;
        if (out == null) {
            out = getLandBiomeAt(x, z, climate);
            if (continent < LITTORAL_WIDTH && !littoral[climate - 1].isEmpty()) {
                final List<RealisticBiome> pool = littoral[climate - 1];
                out = selectBiome(pool, pool.size(), biomeX(x), biomeZ(z));
                littoralSelected = true;
            }
        }

        if (!islandSelected && !littoralSelected && continent < COAST_WIDTH) {
            out = coast(out, climate, x, z);
        }

        return out;
    }
}
