package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.BoulderDecoration;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.tree.BopTrees;
import rtgm.y271727uy.worldgen.feature.tree.TreeWood;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceMountainSnow;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPConiferousForest. */
public final class ConiferousForestBiome extends BopRealisticBiome {
    public ConiferousForestBiome() { super("coniferous_forest", 0.45f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainMountainRiver(x, z, world, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceMountainSnow(Surfaces.GRASS, Surfaces.DIRT, false, null, 0.45f);
    }

    @Override
    public void decorate(DecorationContext context) {
        BoulderDecoration.boulders(context, Blocks.COBBLESTONE, 1, 16, 95);
        FallenLogDecoration.log(context, TreeWood.FIR, 16, 3, 5, 80);
        BopTrees.coniferousForest(context);
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) { return vegetation == VanillaVegetation.TREES; }
}
