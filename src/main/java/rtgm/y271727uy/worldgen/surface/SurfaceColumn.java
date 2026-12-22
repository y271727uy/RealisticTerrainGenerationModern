package rtgm.y271727uy.worldgen.surface;

import net.minecraft.world.level.block.state.BlockState;

/** A column view of terrain before vanilla surface replacement. Upper bound is exclusive. */
public interface SurfaceColumn {
    int minY();
    int maxY();
    BlockState getBlockState(int x, int y, int z);
    void setBlockState(int x, int y, int z, BlockState state);
}
