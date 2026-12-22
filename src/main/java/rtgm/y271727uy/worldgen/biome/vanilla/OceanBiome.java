package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceOcean;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Sea floor of one climate band. The bands differ only in their carrier biome and temperature. */
public final class OceanBiome extends RealisticBiome {
    private final boolean shallow;

    public OceanBiome(String biome, float temperature, boolean shallow) {
        super(biome, biome, temperature);
        this.shallow = shallow;
    }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainOcean(x, z, world, shallow);
    }

    @Override
    protected SurfaceBase createSurface() { return new SurfaceOcean(shallow); }
    @Override
    public boolean ocean() { return true; }
    @Override
    public boolean allowsRivers() { return false; }
    @Override
    public float surfaceWaterLakes() { return 0f; }
}
