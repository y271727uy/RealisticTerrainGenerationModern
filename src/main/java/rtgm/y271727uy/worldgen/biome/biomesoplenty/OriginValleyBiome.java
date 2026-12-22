package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.tree.TreeWood;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceIslandMountainStone;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPOriginIsland. */
public final class OriginValleyBiome extends BopRealisticBiome {
    public OriginValleyBiome() { super("origin_valley", 0.6f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainIslandTundra(x, z, world, border);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceIslandMountainStone(TreeWood.block("origin_grass_block", Blocks.GRASS_BLOCK), Surfaces.DIRT, 67, Surfaces.SAND, 0f);
    }
}
