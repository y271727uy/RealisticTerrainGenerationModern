package rtgm.y271727uy.worldgen;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * RTGC's generateTerrain rule as a density: every block at or below {@code (int) height} is solid.
 * It must stay outside minecraft:interpolated, otherwise 4-block cells smooth the landform away.
 */
public record TerrainSolid(TerrainNoise noise) implements DensityFunction.SimpleFunction {
    public static final KeyDispatchDataCodec<TerrainSolid> CODEC = KeyDispatchDataCodec.of(
            MapCodec.unit(() -> new TerrainSolid(null)));
    /** Per-block slope close to vanilla's, so structure beards still reshape nearby ground. */
    private static final double SLOPE = 0.0512;

    @Override
    public double compute(FunctionContext context) {
        if (noise == null) throw new IllegalStateException("RTGM terrain noise was not bound to RandomState");
        int x = context.blockX(), z = context.blockZ();
        int top = (int) noise.columns(x, z).height(x, z);
        return Mth.clamp((top + 0.5 - context.blockY()) * SLOPE, -1, 1);
    }

    @Override
    public double minValue() { return -1; }
    @Override
    public double maxValue() { return 1; }
    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
}
