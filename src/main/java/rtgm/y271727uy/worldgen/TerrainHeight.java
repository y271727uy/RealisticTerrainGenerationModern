package rtgm.y271727uy.worldgen;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/** RTGC blended height field; the bank belongs to one RandomState, never to a global world. */
public record TerrainHeight(TerrainNoise noise) implements DensityFunction.SimpleFunction {
    public static final KeyDispatchDataCodec<TerrainHeight> CODEC = KeyDispatchDataCodec.of(
            MapCodec.unit(() -> new TerrainHeight(null)));

    public TerrainHeight withNoise(TerrainNoise bank) { return new TerrainHeight(bank); }

    @Override
    public double compute(FunctionContext context) {
        if (noise == null) throw new IllegalStateException("RTGM terrain noise was not bound to RandomState");
        return noise.columns(context.blockX(), context.blockZ()).height(context.blockX(), context.blockZ());
    }

    // Conservative bounds include every scalar terrain and prevent culling real peaks.
    @Override
    public double minValue() { return -10000; }
    @Override
    public double maxValue() { return 10000; }
    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
}
