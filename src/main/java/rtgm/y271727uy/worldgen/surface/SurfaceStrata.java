package rtgm.y271727uy.worldgen.surface;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.noise.PerlinNoise;

/** Terracotta bands shared by RTGC's mesa and canyon painters, which build the same table from seed 2. */
abstract class SurfaceStrata extends SurfaceBase {
    private final BlockState[] clayColor = new BlockState[100];

    SurfaceStrata(BlockState top, BlockState fill) {
        super(top, fill);
        BlockState[] colors = {Blocks.ORANGE_TERRACOTTA.defaultBlockState(),
                Blocks.LIGHT_GRAY_TERRACOTTA.defaultBlockState(), Blocks.WHITE_TERRACOTTA.defaultBlockState()};
        PerlinNoise perlin = new PerlinNoise(2L);
        for (int i = 0; i < 100; i++) {
            float n = perlin.noise1(i / 3f) * 3f + perlin.noise1(i / 1f) * 0.3f + 1.5f;
            n = n >= 3f ? 2.9f : n < 0f ? 0f : n;
            clayColor[i] = colors[(int) n];
        }
    }

    @Override
    protected final boolean paintsGeology() { return true; }

    @Override
    protected final int minimumPaintY(int minimum, int topStone) {
        // These painters color the solid geology above Y=63, beyond the surface skin.
        return Math.max(minimum, Math.min(topStone - 12, 64));
    }

    protected final BlockState clayColorForHeight(int y) {
        return clayColor[Math.max(0, Math.min(99, y - 60))];
    }
}
