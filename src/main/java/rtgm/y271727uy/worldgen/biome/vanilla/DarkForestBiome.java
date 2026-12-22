package rtgm.y271727uy.worldgen.biome.vanilla;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.biome.VanillaPatch;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.BoulderDecoration;
import rtgm.y271727uy.worldgen.feature.DarkForestDecoration;
import rtgm.y271727uy.worldgen.feature.DeadBushDecoration;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.MushroomPumpkinDecoration;
import rtgm.y271727uy.worldgen.feature.ShrubDecoration;
import rtgm.y271727uy.worldgen.feature.tree.DarkForestTrees;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaRoofedForest. */
public final class DarkForestBiome extends RealisticBiome {
    public DarkForestBiome() { super("dark_forest", "dark_forest", 0.7f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainHilly(x, z, world, river, 230f, 120f, 0f, 260f, 68f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.mountainStone(0f);
    }

    @Override
    public void decorate(DecorationContext context) {
        MushroomPumpkinDecoration.mushrooms(context.world(), context.random(), context.chunk());
        DarkForestTrees.forest(context.world(), context.random(), context.chunk(), context.village());
        FallenLogDecoration.darkForest(context.world(), context.random(), context.chunk(), context.village());
        boolean darkOak = context.random().nextInt(4) != 0;
        Block log = darkOak ? Blocks.DARK_OAK_LOG : Blocks.OAK_LOG;
        Block leaves = darkOak ? Blocks.DARK_OAK_LEAVES : Blocks.OAK_LEAVES;
        ShrubDecoration.decorate(context.world(), context.random(), context.chunk(), context.village(), 3, 100, 1,
                log.defaultBlockState(), leaves.defaultBlockState(), true);
        BoulderDecoration.darkForest(context.world(), context.random(), context.chunk(), context.village(), 16);
        DarkForestDecoration.cobwebs(context.world(), context.random(), context.chunk());
        DeadBushDecoration.decorate(context.world(), context.random(), context.chunk(), 2, 100, 2);
        DarkForestDecoration.bigMushrooms(context.world(), context.random(), context.chunk());
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) {
        return switch (vegetation) {
            case TALL_FLOWERS, DARK_FOREST_TREES -> true;
            default -> false;
        };
    }

    @Override
    public int patchCount(VanillaPatch patch, RandomSource random) {
        return patch == VanillaPatch.FOREST_GRASS ? 3 : -1;
    }

    @Override
    public boolean alwaysTriesDefaultFlowers() { return true; }

    @Override
    public float surfaceWaterLakes() { return 0.5f; }
}
