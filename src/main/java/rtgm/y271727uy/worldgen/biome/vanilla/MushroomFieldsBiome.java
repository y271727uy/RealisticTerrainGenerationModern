package rtgm.y271727uy.worldgen.biome.vanilla;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaMushroomIsland. */
public final class MushroomFieldsBiome extends RealisticBiome {
    public MushroomFieldsBiome() { super("mushroom_fields", "mushroom_fields", 0.9f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainSmallIsland(x, z, world, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.grassland(Blocks.MYCELIUM.defaultBlockState());
    }
}
