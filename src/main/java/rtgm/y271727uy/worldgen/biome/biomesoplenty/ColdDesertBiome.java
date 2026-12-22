package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceDesertMountain;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPColdDesert. */
public final class ColdDesertBiome extends BopRealisticBiome {
    public ColdDesertBiome() { super("cold_desert", 0.25f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return Math.max(68f, TerrainBase.terrainHilly(x, z, world, river, 150f, 50f, 0f, 260f, 68f));
    }

    @Override
    public boolean hasPrecipitation() { return false; }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceDesertMountain(Blocks.GRAVEL.defaultBlockState(), Surfaces.STONE, false, null, 0f, 1.5f, 60f, 65f, 1.5f);
    }
}
