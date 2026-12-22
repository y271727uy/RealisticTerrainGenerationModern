package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.tree.TreeWood;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceGrassland;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPWasteland. */
public final class WastelandBiome extends BopRealisticBiome {
    public WastelandBiome() { super("wasteland", 2f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainHighland(x, z, world, river, 10f, 80f, 68f, 200f);
    }

    @Override
    protected SurfaceBase createSurface() {
        // The 1.12 dried sand is gone from the modern mod.
        BlockState salt = TreeWood.block("dried_salt", Blocks.SAND);
        return new SurfaceGrassland(salt, salt, Surfaces.STONE, Surfaces.COBBLESTONE);
    }
}
