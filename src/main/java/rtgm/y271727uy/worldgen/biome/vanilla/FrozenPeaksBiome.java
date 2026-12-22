package rtgm.y271727uy.worldgen.biome.vanilla;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceMountainSnow;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Modern frozen peaks on the terrain of RTGC RealisticBiomeBOPGlacier. */
public final class FrozenPeaksBiome extends RealisticBiome {
    public FrozenPeaksBiome() { super("frozen_peaks", "frozen_peaks", -0.7f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainMountainSpikes(x, z, world, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceMountainSnow(Blocks.SNOW_BLOCK.defaultBlockState(), Blocks.PACKED_ICE.defaultBlockState(), false, null, 0.2f);
    }

    @Override
    public boolean allowsRivers() { return false; }

    @Override
    public boolean rockyCoast() { return true; }
}
