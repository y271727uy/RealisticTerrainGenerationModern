package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceGrasslandMix1;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPDeadSwamp. */
public final class OldGrowthDeadForestBiome extends BopRealisticBiome {
    public OldGrowthDeadForestBiome() { super("old_growth_dead_forest", 0.3f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainMarsh(x, z, world, 62f, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceGrasslandMix1(Surfaces.GRASS, Surfaces.DIRT, Blocks.PODZOL.defaultBlockState(), Surfaces.STONE, Surfaces.COBBLESTONE, 13f, 0.4f);
    }
}
