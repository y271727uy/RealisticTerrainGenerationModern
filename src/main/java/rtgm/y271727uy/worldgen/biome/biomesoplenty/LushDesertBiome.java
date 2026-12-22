package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.BoulderDecoration;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.JungleDecoration;
import rtgm.y271727uy.worldgen.feature.tree.TreeWood;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceGrassland;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPLushDesert. */
public final class LushDesertBiome extends BopRealisticBiome {
    public LushDesertBiome() { super("lush_desert", 0.9f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainGrasslandHills(x, z, world, river, 90f, 180f, 13f, 100f, 38f, 260f, 71f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceGrassland(TreeWood.block("orange_sand", Blocks.RED_SAND), TreeWood.block("orange_sandstone", Blocks.RED_SANDSTONE), Surfaces.STONE, Surfaces.COBBLESTONE);
    }

    @Override
    public void decorate(DecorationContext context) {
        BoulderDecoration.boulders(context, Blocks.COBBLESTONE, 1, 16, 80);
        FallenLogDecoration.randomLog(context, 12, 3, 5, TreeWood.DARK_OAK, TreeWood.DEAD, TreeWood.OAK);
        JungleDecoration.cacti(context.world(), context.random(), context.chunk(), 110);
    }
}
