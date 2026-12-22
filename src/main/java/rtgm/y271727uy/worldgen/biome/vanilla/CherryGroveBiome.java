package rtgm.y271727uy.worldgen.biome.vanilla;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.BoulderDecoration;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.tree.TreeWood;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceMountainStone;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Modern cherry grove on the terrain of RTGC RealisticBiomeBOPCherryBlossomGrove. */
public final class CherryGroveBiome extends RealisticBiome {
    public CherryGroveBiome() { super("cherry_grove", "cherry_grove", 0.5f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainHighland(x, z, world, river, 6f, 120f, 65f, 200f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceMountainStone(Surfaces.GRASS, Surfaces.DIRT, true, Surfaces.SAND, 0.45f, 1.5f, 60f, 65f, 1.5f);
    }

    @Override
    public void decorate(DecorationContext context) {
        BoulderDecoration.boulders(context, Blocks.COBBLESTONE, 2, 16, 95);
        FallenLogDecoration.log(context, TreeWood.CHERRY, 16, 2, 5, 100);
    }
}
