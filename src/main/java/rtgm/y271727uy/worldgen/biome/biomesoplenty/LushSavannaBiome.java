package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.tree.TreeWood;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceGrasslandMix1;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Modern Biomes O' Plenty biome without an RTGC version; uses RTGC's brushland terrain and the biome's own vegetation. */
public final class LushSavannaBiome extends BopRealisticBiome {
    public LushSavannaBiome() { super("lush_savanna", 0.9f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainGrasslandHills(x, z, world, river, 90f, 180f, 13f, 100f, 38f, 260f, 71f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceGrasslandMix1(Surfaces.GRASS, Surfaces.DIRT, TreeWood.block("orange_sand", Blocks.RED_SAND), Surfaces.STONE, Surfaces.COBBLESTONE, 13f, 0.27f);
    }
}
