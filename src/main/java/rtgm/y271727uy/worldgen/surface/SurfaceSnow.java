package rtgm.y271727uy.worldgen.surface;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;

/** RTGC fractional-height snow cap, adapted to the column's build ceiling. */
public final class SurfaceSnow {
    private SurfaceSnow() {}

    public static void calcSnowHeight(int x, int y, int z, SurfaceColumn column, float[] heights) {
        if (y < column.maxY() - 2) {
            int index = x * 16 + z;
            byte height = (byte) ((heights[index] - ((int) heights[index])) * 8);
            if (height > 7) {
                column.setBlockState(x, y + 2, z, Blocks.SNOW.defaultBlockState());
                column.setBlockState(x, y + 1, z, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 7));
            } else if (height > 0) {
                column.setBlockState(x, y + 1, z, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, (int) height));
            }
        }
    }
}
