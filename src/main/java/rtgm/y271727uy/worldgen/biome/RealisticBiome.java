package rtgm.y271727uy.worldgen.biome;

import net.minecraft.resources.ResourceLocation;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;

/**
 * Modern counterpart of RTGC's RealisticBiomeBase: one class owns a biome's terrain, surface and decorations.
 * Register instances through {@link RealisticBiomes#register} before the first world is created.
 */
public abstract class RealisticBiome {
    private final ResourceLocation id;
    private final ResourceLocation biome;
    private final float temperature;
    private volatile SurfaceBase surface;
    int index = -1;

    /**
     * @param id          unique name of this landscape
     * @param biome       registered Minecraft biome that carries it; several landscapes may share one carrier
     * @param temperature RTGC host temperature, used for frozen rivers and snow
     */
    protected RealisticBiome(ResourceLocation id, ResourceLocation biome, float temperature) {
        this.id = id;
        this.biome = biome;
        this.temperature = temperature;
    }

    /** RTGM's own landscapes carried by vanilla biomes. */
    protected RealisticBiome(String id, String vanillaBiome, float temperature) {
        this(new ResourceLocation(RTGMod.MOD_ID, id), new ResourceLocation("minecraft", vanillaBiome), temperature);
    }

    /**
     * Scalar height of this biome alone; the layout blends neighbouring biomes afterwards.
     *
     * @param border blend weight of this biome at the column
     * @param river  0 in a river centre, 1 on dry land
     * @param ocean  0 in open sea, 2 well inland
     */
    protected abstract float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean);

    /** Creates the painter once. It is shared by all worker threads and must not keep per-chunk state. */
    protected abstract SurfaceBase createSurface();

    /** Places this biome's decorations. Call order is part of the result because all passes share one random. */
    public void decorate(DecorationContext context) {}

    /** RTGC's ALLOW_RIVERS default. */
    public boolean allowsRivers() { return true; }
    public boolean ocean() { return false; }
    public boolean mountainChain() { return false; }
    /** Whether submerged river columns become the river biome; swamps keep their own water. */
    public boolean hostsRiverBiome() { return !ocean(); }
    /** Paints RTGC's lush desert riverbank over the normal surface. */
    public boolean oasisRiverbanks() { return false; }
    /** Whether this land meets the sea as a stony shore instead of a beach. */
    public boolean rockyCoast() { return false; }
    /** RTGC's SURFACE_WATER_LAKE_MULT default. */
    public float surfaceWaterLakes() { return 0.4f; }
    /** Whether snow falls where it is cold enough. */
    public boolean hasPrecipitation() { return true; }
    public boolean replaces(VanillaVegetation vegetation) { return false; }
    /** Attempts per chunk for a native patch, or -1 to keep the data pack's count. */
    public int patchCount(VanillaPatch patch, net.minecraft.util.RandomSource random) { return -1; }
    /** Runs the native default flower patch in every chunk instead of by rarity. */
    public boolean alwaysTriesDefaultFlowers() { return false; }

    public final float height(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return terrain(world, x, z, border, allowsRivers() ? river : 1f, ocean);
    }

    public final SurfaceBase surface() {
        SurfaceBase result = surface;
        if (result == null) synchronized (this) {
            result = surface;
            if (result == null) surface = result = createSurface();
        }
        return result;
    }

    public final ResourceLocation id() { return id; }
    public final ResourceLocation biome() { return biome; }
    public final float temperature() { return temperature; }

    /** Position in {@link RealisticBiomes#all()}; blending sums and decoration passes run in this order. */
    public final int index() {
        if (index < 0) throw new IllegalStateException(id + " is not registered");
        return index;
    }

    @Override
    public final String toString() { return id.toString(); }
}
