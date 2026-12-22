package rtgm.y271727uy.worldgen.compat;

import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceCliff;
import rtgm.y271727uy.worldgen.surface.SurfaceColumn;
import rtgm.y271727uy.worldgen.surface.SurfaceContext;

/** Leaves the biome's own surface rules in place and only bares RTGC's cliffs. */
final class NativeSurface extends SurfaceBase {
    private final boolean cliffs;

    NativeSurface(boolean cliffs) {
        super(Blocks.STONE.defaultBlockState(), Blocks.STONE.defaultBlockState());
        this.cliffs = cliffs;
    }

    @Override
    public void paintTerrain(SurfaceColumn column, int worldX, int worldZ, int x, int z, int depth, SurfaceContext context,
                             float[] heights, float river, Biome[] base) {
        if (!cliffs || SurfaceCliff.calcCliff(x, z, heights, river) <= 1.4f) return;
        for (int y = column.maxY() - 1; y >= column.minY(); y--) {
            if (!column.getBlockState(x, y, z).is(Blocks.STONE)) continue;
            for (int layer = 0; layer < 10 && y - layer >= column.minY(); layer++) {
                if (!column.getBlockState(x, y - layer, z).is(Blocks.STONE)) return;
                column.setBlockState(x, y - layer, z, layer < 2 && context.rand().nextInt(3) == 0 ? hcCobble() : hcStone());
            }
            return;
        }
    }
}
