package rtgm.y271727uy.worldgen.compat;

import net.minecraft.resources.ResourceLocation;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;

/** RTGC terrain below a biome from any mod or data pack, which keeps its own surface and vegetation. */
public final class AutoLandscape extends RealisticBiome {
    private final Relief relief;
    private final boolean precipitation;

    public AutoLandscape(ResourceLocation biome, float temperature, boolean precipitation, Relief relief) {
        super(id(biome), biome, temperature);
        this.relief = relief;
        this.precipitation = precipitation;
    }

    public static ResourceLocation id(ResourceLocation biome) {
        return new ResourceLocation(RTGMod.MOD_ID, "auto/" + biome.getNamespace() + "/" + biome.getPath());
    }

    public Relief relief() { return relief; }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return relief.height(world, x, z, border, river, ocean);
    }

    @Override
    protected SurfaceBase createSurface() { return new NativeSurface(!relief.sea()); }
    @Override
    public boolean ocean() { return relief.sea(); }
    @Override
    public boolean hasPrecipitation() { return precipitation; }
    @Override
    public boolean allowsRivers() { return !relief.sea() && relief != Relief.PEAKS; }
    @Override
    public boolean hostsRiverBiome() { return !relief.sea() && relief != Relief.SWAMP; }
    @Override
    public boolean rockyCoast() { return relief.steep(); }
    @Override
    public float surfaceWaterLakes() { return relief.sea() || relief == Relief.SWAMP || relief == Relief.DUNES ? 0f : 0.4f; }
}
