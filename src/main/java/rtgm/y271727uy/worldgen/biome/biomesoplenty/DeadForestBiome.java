package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.BoulderDecoration;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.tree.TreeWood;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPDeadForest. */
public final class DeadForestBiome extends BopRealisticBiome {
    public DeadForestBiome() { super("dead_forest", 0.2f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainGrasslandHills(x, z, world, river, 50f, 180f, 13f, 100f, 28f, 260f, 70f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.grassland(Surfaces.GRASS);
    }

    @Override
    public void decorate(DecorationContext context) {
        BoulderDecoration.boulders(context, Blocks.COBBLESTONE, 1, 16, 95);
        // RTGC keeps subtracting weights after a hit, so the common entry is followed by the rare one.
        if (context.random().nextInt(13) < 12) FallenLogDecoration.log(context, TreeWood.SPRUCE, 10, 3, 5, 100);
        FallenLogDecoration.log(context, TreeWood.DEAD, 10, 3, 5, 100);
    }
}
