package rtgm.y271727uy.worldgen.biome.vanilla;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceMountainStoneMix1;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** RTGC's RealisticBiomeMountainChain: ranges raised between two climates that never normally meet. */
public final class MountainChainBiome extends RealisticBiome {
    public MountainChainBiome(String id, String biome, float temperature) {
        super(id, biome, temperature);
    }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainHilly(x, z, world, river, 230f, 120f, 0f, 260f, 120f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceMountainStoneMix1(Surfaces.GRASS, Surfaces.DIRT, false, null,
                0f, 1.5f, 60f, 65f, 1.5f, Blocks.CYAN_TERRACOTTA.defaultBlockState(), 0.20f);
    }

    @Override
    public boolean mountainChain() { return true; }
}
