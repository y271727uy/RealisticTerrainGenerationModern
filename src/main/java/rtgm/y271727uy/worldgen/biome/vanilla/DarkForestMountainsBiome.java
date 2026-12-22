package rtgm.y271727uy.worldgen.biome.vanilla;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.BoulderDecoration;
import rtgm.y271727uy.worldgen.feature.DeadBushDecoration;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.MushroomPumpkinDecoration;
import rtgm.y271727uy.worldgen.feature.ShrubDecoration;
import rtgm.y271727uy.worldgen.feature.tree.DarkForestTrees;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaRoofedForestM. */
public final class DarkForestMountainsBiome extends RealisticBiome {
    public DarkForestMountainsBiome() { super("dark_forest_mountains", "dark_forest", 0.7f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainGrasslandMountains(x, z, world, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.mountainStone(0.6f);
    }

    @Override
    public void decorate(DecorationContext context) {
        BoulderDecoration.darkForest(context.world(), context.random(), context.chunk(), context.village(), 20);
        DarkForestTrees.mountains(context.world(), context.noise(), context.random(), context.chunk(), context.village());
        FallenLogDecoration.darkForest(context.world(), context.random(), context.chunk(), context.village());
        ShrubDecoration.decorate(context.world(), context.random(), context.chunk(), context.village(), 1, 110, 1,
                Blocks.OAK_LOG.defaultBlockState(), Blocks.OAK_LEAVES.defaultBlockState(), true);
        DeadBushDecoration.decorate(context.world(), context.random(), context.chunk(), 1, 128, 16);
        MushroomPumpkinDecoration.mushrooms(context.world(), context.random(), context.chunk());
    }
}
