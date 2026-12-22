package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPEucalyptusForest. Its trees used woods or shapes the modern biome no longer has; the biome's own vegetation grows instead. */
public final class RainforestBiome extends BopRealisticBiome {
    public RainforestBiome() { super("rainforest", 1.2f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainSwampMountain(x, z, world, river, 135f, 300f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.mountainStone(0.95f);
    }
}
