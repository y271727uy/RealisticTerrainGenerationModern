package rtgm.y271727uy.worldgen.biome.vanilla;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.MushroomPumpkinDecoration;
import rtgm.y271727uy.worldgen.feature.ShrubDecoration;
import rtgm.y271727uy.worldgen.feature.tree.SwampTrees;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaSwampland. */
public final class SwampBiome extends RealisticBiome {
    public SwampBiome() { super("swamp", "swamp", 0.8f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainMarsh(x, z, world, 62f, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.grassland(Surfaces.GRASS);
    }

    @Override
    public void decorate(DecorationContext context) {
        SwampTrees.swamp(context.world(), context.noise(), context.random(), context.chunk(), context.village());
        ShrubDecoration.decorate(context.world(), context.random(), context.chunk(), context.village(), 2, 100, 1,
                Blocks.OAK_LOG.defaultBlockState(), Blocks.OAK_LEAVES.defaultBlockState(), true);
        FallenLogDecoration.swamp(context.world(), context.random(), context.chunk(), context.village());
        MushroomPumpkinDecoration.pumpkins(context.world(), context.random(), context.chunk());
    }

    @Override
    public boolean hostsRiverBiome() { return false; }
}
