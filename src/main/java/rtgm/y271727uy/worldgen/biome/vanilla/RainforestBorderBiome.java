package rtgm.y271727uy.worldgen.biome.vanilla;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.ShrubDecoration;
import rtgm.y271727uy.worldgen.feature.tree.RainforestTrees;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPRainforest. */
public final class RainforestBorderBiome extends RealisticBiome {
    public RainforestBorderBiome() { super("rainforest_border", "sparse_jungle", 0.95f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainSwampMountain(x, z, world, river, 120f, 300f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.mountainStone(1.3f);
    }

    @Override
    public void decorate(DecorationContext context) {
        RainforestTrees.decorate(context.world(), context.noise(), context.random(), context.chunk(), context.village());
        ShrubDecoration.decorate(context.world(), context.random(), context.chunk(), context.village(), 4, 255, 1,
                Blocks.OAK_LOG.defaultBlockState(), Blocks.OAK_LEAVES.defaultBlockState(), false,
                RainforestTrees::floweringOak);
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) {
        return vegetation == VanillaVegetation.TREES;
    }
}
