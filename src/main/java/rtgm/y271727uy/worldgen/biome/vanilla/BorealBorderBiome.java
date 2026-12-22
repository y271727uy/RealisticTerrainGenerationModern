package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.tree.BorealForestTrees;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceMountainSnow;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPBorealForest. */
public final class BorealBorderBiome extends RealisticBiome {
    public BorealBorderBiome() { super("boreal_border", "old_growth_spruce_taiga", 0.25f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainMountainSpikes(x, z, world, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceMountainSnow(Surfaces.GRASS, Surfaces.DIRT, true,
                Surfaces.SAND, 0.45f, 1.5f, 60f, 65f, 0.4f, 130f, 50f, 1.5f);
    }

    @Override
    public void decorate(DecorationContext context) {
        BorealForestTrees.decorate(context.world(), context.noise(), context.random(), context.chunk(), context.village());
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) {
        return vegetation == VanillaVegetation.TREES;
    }
}
