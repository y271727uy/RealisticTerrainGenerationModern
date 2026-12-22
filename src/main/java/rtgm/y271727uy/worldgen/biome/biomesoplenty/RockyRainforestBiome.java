package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceGrasslandMix1;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPOvergrownCliffs. */
public final class RockyRainforestBiome extends BopRealisticBiome {
    public RockyRainforestBiome() { super("rocky_rainforest", 1.2f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainMountainRiver(x, z, world, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceGrasslandMix1(Surfaces.GRASS, Surfaces.DIRT, Blocks.TERRACOTTA.defaultBlockState(), Surfaces.STONE, Blocks.GRAVEL.defaultBlockState(), 13f, 0.5f);
    }
}
