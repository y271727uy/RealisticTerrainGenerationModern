package rtgm.y271727uy.worldgen;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Adapt shore distance in blocks to the normalized climate channel used by spawn/cave queries. */
public record LayoutContinents(TerrainNoise noise) implements DensityFunction.SimpleFunction {
    public static final KeyDispatchDataCodec<LayoutContinents> CODEC = KeyDispatchDataCodec.of(
            MapCodec.unit(() -> new LayoutContinents(null)));

    @Override
    public double compute(FunctionContext context) {
        if (noise == null) throw new IllegalStateException("Unseeded RTGM continentalness");
        double shore = noise.layout().getContinentValue(context.blockX(), context.blockZ());
        return shore < 0 ? Math.max(-1, -0.11 + shore / 700.0) : Mth.clamp(-0.11 + shore / 4000.0, -0.11, 1);
    }

    @Override
    public double minValue() { return -1; }
    @Override
    public double maxValue() { return 1; }
    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
}
