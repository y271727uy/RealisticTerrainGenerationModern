package rtgm.y271727uy.worldgen.biome.vanilla;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceGrasslandMix1;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Modern stony shore on the terrain of RTGC RealisticBiomeVanillaStoneBeach. */
public final class StonyShoreBiome extends RealisticBiome {
    public StonyShoreBiome() { super("stony_shore", "stony_shore", 0.2f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainCoastDunes(x, z, world, river, ocean);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceGrasslandMix1(Surfaces.STONE, Surfaces.STONE, Blocks.GRAVEL.defaultBlockState(), Surfaces.STONE, Surfaces.COBBLESTONE, 13f, 0.27f);
    }
}
