package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceMountainSnow;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaIceMountains. */
public final class SnowySlopesBiome extends RealisticBiome {
    public SnowySlopesBiome() { super("snowy_slopes", "snowy_slopes", -0.3f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainMountainSpikes(x, z, world, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceMountainSnow(Surfaces.GRASS, Surfaces.DIRT, false, null, 0.2f);
    }

    @Override
    public boolean allowsRivers() { return false; }

    @Override
    public boolean rockyCoast() { return true; }
}
