package rtgm.y271727uy.worldgen.surface;

import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Default RTGC materials; old Forge configuration and metadata APIs are replaced by states. */
public abstract class SurfaceBase {
    protected final BlockState topBlock;
    protected final BlockState fillerBlock;

    protected SurfaceBase(BlockState top, BlockState fill) {
        topBlock = top;
        fillerBlock = fill;
    }

    protected BlockState hcStone() { return Blocks.STONE.defaultBlockState(); }
    protected BlockState hcCobble() { return Blocks.COBBLESTONE.defaultBlockState(); }
    /** Whether the painter colors solid rock below the skin and must see through modern caves. */
    protected boolean paintsGeology() { return false; }
    protected int minimumPaintY(int minimum, int topStone) {
        return Math.max(minimum, topStone - 12);
    }

    public abstract void paintTerrain(SurfaceColumn column, int worldX, int worldZ, int localX, int localZ,
                                      int depth, SurfaceContext context, float[] heights, float river, Biome[] base);
}
