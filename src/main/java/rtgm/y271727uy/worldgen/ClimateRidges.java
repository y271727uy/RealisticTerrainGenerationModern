package rtgm.y271727uy.worldgen;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Carries the world-local noise bank through the climate sampler without global caches. */
public record ClimateRidges(DensityFunction input, TerrainNoise noise) implements DensityFunction.SimpleFunction {
    public static final KeyDispatchDataCodec<ClimateRidges> CODEC = KeyDispatchDataCodec.of(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("input").xmap(ClimateRidges::new, ClimateRidges::input));

    public ClimateRidges(DensityFunction input) {
        this(input, null);
    }

    @Override
    public double compute(FunctionContext context) {
        return input.compute(context);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new ClimateRidges(input.mapAll(visitor), noise));
    }

    @Override
    public double minValue() { return input.minValue(); }

    @Override
    public double maxValue() { return input.maxValue(); }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
}
