package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.feature.tree.TreeWood;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceGrassland;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Modern Biomes O' Plenty biome without an RTGC version; uses RTGC's steppe terrain and the biome's own vegetation. */
public final class VolcanicPlainsBiome extends BopRealisticBiome {
    public VolcanicPlainsBiome() { super("volcanic_plains", 0.95f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainGrasslandHills(x, z, world, river, 90f, 180f, 13f, 100f, 38f, 260f, 71f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceGrassland(TreeWood.block("black_sand", Blocks.GRAVEL), TreeWood.block("black_sandstone", Blocks.BASALT), Blocks.BASALT.defaultBlockState(), Blocks.SMOOTH_BASALT.defaultBlockState());
    }
}
