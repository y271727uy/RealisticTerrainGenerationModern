package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceGrasslandMix1;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPCrag. */
public final class CragBiome extends BopRealisticBiome {
    private static final float[] STEPS = {2f, 0.5f, 6.5f, 0.5f, 14f, 0.5f, 19f, 0.5f};

    public CragBiome() { super("crag", 0.6f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainCanyon(x, z, world, river, STEPS, border, 35f, STEPS.length, false, 69f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceGrasslandMix1(Blocks.GRAVEL.defaultBlockState(), Surfaces.STONE, Surfaces.STONE, Surfaces.STONE, Surfaces.COBBLESTONE, 26f, 0f);
    }

    @Override
    public boolean allowsRivers() { return false; }

    @Override
    public boolean rockyCoast() { return true; }
}
