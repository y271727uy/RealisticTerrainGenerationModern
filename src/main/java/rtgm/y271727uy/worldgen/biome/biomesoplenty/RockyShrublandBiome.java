package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.BoulderDecoration;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceGrasslandMix1;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Modern Biomes O' Plenty biome without an RTGC version; uses RTGC's shrubland terrain and the biome's own vegetation. */
public final class RockyShrublandBiome extends BopRealisticBiome {
    public RockyShrublandBiome() { super("rocky_shrubland", 0.6f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainGrasslandHills(x, z, world, river, 90f, 180f, 13f, 100f, 38f, 260f, 71f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceGrasslandMix1(Surfaces.GRASS, Surfaces.DIRT, Surfaces.STONE, Surfaces.STONE, Surfaces.COBBLESTONE, 13f, 0.27f);
    }

    @Override
    public void decorate(DecorationContext context) {
        BoulderDecoration.boulders(context, Blocks.COBBLESTONE, 2, 8, 95);
    }
}
