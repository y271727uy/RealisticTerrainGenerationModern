package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Modern Biomes O' Plenty biome without an RTGC version; uses RTGC's wasteland terrain and the biome's own vegetation. */
public final class WastelandSteppeBiome extends BopRealisticBiome {
    public WastelandSteppeBiome() { super("wasteland_steppe", 2f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainHighland(x, z, world, river, 10f, 80f, 68f, 200f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.grassland(Surfaces.GRASS);
    }
}
