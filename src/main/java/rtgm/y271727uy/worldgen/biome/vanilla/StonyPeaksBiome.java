package rtgm.y271727uy.worldgen.biome.vanilla;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceGrasslandMix1;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Modern stony peaks on the terrain of RTGC RealisticBiomeBOPAlps. */
public final class StonyPeaksBiome extends RealisticBiome {
    public StonyPeaksBiome() { super("stony_peaks", "stony_peaks", 1f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainMountain(x, z, world, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceGrasslandMix1(Surfaces.STONE, Surfaces.STONE, Blocks.CALCITE.defaultBlockState(), Surfaces.STONE, Surfaces.COBBLESTONE, 26f, 0.5f);
    }

    @Override
    public boolean allowsRivers() { return false; }

    @Override
    public boolean rockyCoast() { return true; }
}
