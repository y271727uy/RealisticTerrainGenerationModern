package rtgm.y271727uy.worldgen;

import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;

/** The one place that finds a world's terrain. Null means the world does not use RTGM's noise settings. */
public final class TerrainAccess {
    /** Implemented by every {@link RandomState}, where other mods' replaced climate samplers cannot hide the terrain. */
    public interface Bound {
        TerrainNoise rtgm$terrain();
    }

    private TerrainAccess() {}

    public static TerrainNoise of(RandomState state) { return ((Bound) (Object) state).rtgm$terrain(); }

    /** Null as well when another mod wrapped the sampler's functions. */
    static TerrainNoise of(Climate.Sampler sampler) { return of(sampler.weirdness()); }

    public static TerrainNoise of(DensityFunction ridges) {
        return ridges instanceof ClimateRidges carrier ? carrier.noise() : null;
    }
}
