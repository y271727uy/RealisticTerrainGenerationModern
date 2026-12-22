package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.BoulderDecoration;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.tree.TreeWood;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceMountainStone;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPRedwoodForest. */
public final class RedwoodForestBiome extends BopRealisticBiome {
    public RedwoodForestBiome() { super("redwood_forest", 0.8f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainGrasslandHills(x, z, world, river, 80f, 180f, 13f, 100f, 38f, 260f, 71f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceMountainStone(Blocks.PODZOL.defaultBlockState(), Surfaces.DIRT, false, null, 0.4f);
    }

    @Override
    public void decorate(DecorationContext context) {
        BoulderDecoration.boulders(context, Blocks.COBBLESTONE, 1, 16, 80);
        FallenLogDecoration.log(context, TreeWood.REDWOOD, 12, 3, 9, 80);
    }
}
