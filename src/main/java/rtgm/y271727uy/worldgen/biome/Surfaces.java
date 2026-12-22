package rtgm.y271727uy.worldgen.biome;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.surface.*;

/** Painter configurations that several RTGC biomes repeat. */
public final class Surfaces {
    public static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();
    public static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
    public static final BlockState SAND = Blocks.SAND.defaultBlockState();
    public static final BlockState STONE = Blocks.STONE.defaultBlockState();
    public static final BlockState COBBLESTONE = Blocks.COBBLESTONE.defaultBlockState();

    private Surfaces() {}

    public static SurfaceBase grassland(BlockState top) {
        return new SurfaceGrassland(top, DIRT, STONE, COBBLESTONE);
    }

    public static SurfaceBase mountainStone(float minCliff) {
        return new SurfaceMountainStone(GRASS, DIRT, false, null, minCliff);
    }

    /** Snowy cliffs with a sandy waterline; RTGC also paints its river beds with it. */
    public static SurfaceBase sandyMountainSnow() {
        return new SurfaceMountainSnow(GRASS, DIRT, true, SAND, 0.2f);
    }

    public static SurfaceBase mesa() {
        return new SurfaceMesa(SAND, SAND, (byte) 1);
    }
}
