package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceMountainStone;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Modern bamboo jungle on the terrain of RTGC RealisticBiomeBOPBambooForest. */
public final class BambooJungleBiome extends RealisticBiome {
    public BambooJungleBiome() { super("bamboo_jungle", "bamboo_jungle", 0.95f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainSwampMountain(x, z, world, river, 135f, 300f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceMountainStone(Surfaces.GRASS, Surfaces.DIRT, false, null, 0.95f);
    }
}
