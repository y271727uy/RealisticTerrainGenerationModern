package rtgm.y271727uy.worldgen.terrain;

import rtgm.y271727uy.worldgen.noise.ContinentalNoise;
import rtgm.y271727uy.worldgen.noise.PerlinNoise;
import rtgm.y271727uy.worldgen.noise.RwgLayoutConfig;
import rtgm.y271727uy.worldgen.noise.RwgCellNoise;

/** RTGC RtgBiomeLayout's river warp, valley influence and riverbed carving. */
public final class RiverNetwork {
    private static final float WARP_DIVISOR = 240f;
    private static final float WARP_STRENGTH = 220f;
    private static final double SEPARATION = 1250D;
    private static final float BED = 59f;
    private final PerlinNoise perlin;
    private final RwgCellNoise cell;
    private final ContinentalNoise continents;

    public RiverNetwork(long seed, PerlinNoise perlin, ContinentalNoise continents) {
        this.perlin = perlin;
        this.continents = continents;
        cell = new RwgCellNoise(seed, (short) 0);
        cell.setUseDistance(true);
    }

    public float strength(int x, int z) {
        float raw = rawStrength(x, z);
        if (raw >= 0f || RwgLayoutConfig.averageLandmarksPerTypeAndContinent <= 0f) return raw;
        long vicinity = continents.getVolcanoVicinityCoordinates(RtgTerrainLayout.landmassX(x),
                RtgTerrainLayout.landmassZ(z));
        if (vicinity == Long.MIN_VALUE) return raw;
        float localX = ContinentalNoise.unpackVolcanoX(vicinity);
        float localZ = ContinentalNoise.unpackVolcanoY(vicinity);
        float distance = (float) Math.sqrt(localX * localX + localZ * localZ);
        if (distance <= ContinentalNoise.VOLCANO_RADIUS) return 0f;
        return raw * (float) ((distance - ContinentalNoise.VOLCANO_RADIUS)
                / (ContinentalNoise.VOLCANO_ISLAND_RADIUS - ContinentalNoise.VOLCANO_RADIUS));
    }

    /** Unmodified river field used to reject volcanic sites that overlap a river. */
    public float rawStrength(int x, int z) {
        float px = x + perlin.noise1(z / WARP_DIVISOR) * WARP_STRENGTH;
        float pz = z + perlin.noise1(x / WARP_DIVISOR) * WARP_STRENGTH;
        return cell.border(px / SEPARATION, pz / SEPARATION, 50D / 300D, 1f);
    }

    public float carving(int x, int z) {
        float px = x + perlin.noise1(z / WARP_DIVISOR) * WARP_STRENGTH;
        float pz = z + perlin.noise1(x / WARP_DIVISOR) * WARP_STRENGTH;
        return cell.border(px / SEPARATION, pz / SEPARATION, 50D / 1300D, 1f);
    }

    public float tunnelStrength(int x, int z) {
        // RTGC's tunnel band normalizes to the same 50 / 1300 width as the surface channel.
        return -carving(x, z);
    }

    public float junctionStrength(int x, int z) {
        float px = x + perlin.noise1(z / WARP_DIVISOR) * WARP_STRENGTH;
        float pz = z + perlin.noise1(x / WARP_DIVISOR) * WARP_STRENGTH;
        return -cell.junction(px / SEPARATION, pz / SEPARATION, 60D / SEPARATION, 1f);
    }

    public float carve(int x, int z, float strength, float height) {
        if (strength < 0f && height > BED) {
            float carving = carving(x, z);
            return height * (carving + 1f)
                    + (BED + perlin.noise2(x / 12f, z / 12f) * 2f
                    + perlin.noise2(x / 8f, z / 8f) * 1.5f) * -carving;
        }
        return height;
    }
}
