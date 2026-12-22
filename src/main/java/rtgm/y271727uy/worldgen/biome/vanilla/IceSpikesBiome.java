package rtgm.y271727uy.worldgen.biome.vanilla;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.ShrubDecoration;
import rtgm.y271727uy.worldgen.feature.tree.IceSpikes;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaIcePlainsSpikes. */
public final class IceSpikesBiome extends RealisticBiome {
    public IceSpikesBiome() { super("ice_spikes", "ice_spikes", 0.0f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainHighland(x, z, world, river, 0f, 140f, 68f, 200f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.grassland(Surfaces.GRASS);
    }

    @Override
    public void decorate(DecorationContext context) {
        IceSpikes.decorate(context.world(), context.noise(), context.random(), context.chunk(), context.village());
        ShrubDecoration.decorate(context.world(), context.random(), context.chunk(), context.village(), 3, 140, 3,
                Blocks.PACKED_ICE.defaultBlockState(), Blocks.AIR.defaultBlockState(), true);
    }
}
