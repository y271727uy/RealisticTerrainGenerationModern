package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.tree.TreeWood;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceGrasslandMix1;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Modern Biomes O' Plenty biome without an RTGC version; uses RTGC's woodland terrain and the biome's own vegetation. */
public final class OldGrowthWoodlandBiome extends BopRealisticBiome {
    public OldGrowthWoodlandBiome() { super("old_growth_woodland", 0.8f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainHighland(x, z, world, river, 0f, 140f, 68f, 200f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceGrasslandMix1(Surfaces.GRASS, Surfaces.DIRT, Blocks.COARSE_DIRT.defaultBlockState(), Surfaces.STONE, Surfaces.COBBLESTONE, 13f, 0.4f);
    }

    @Override
    public void decorate(DecorationContext context) {
        FallenLogDecoration.log(context, TreeWood.OAK, 8, 4, 7, 100);
    }
}
