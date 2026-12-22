package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.BitRandomSource;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;

/** Adapt modern feature calls onto the existing legacy stream without reseeding it. */
public final class LegacyFeatureRandom implements BitRandomSource {
    private final Random random;
    public LegacyFeatureRandom(Random random) { this.random = random; }
    @Override public int next(int bits) { return random.nextInt() >>> (32 - bits); }
    @Override public void setSeed(long seed) { random.setSeed(seed); }
    @Override public double nextGaussian() { return random.nextGaussian(); }
    @Override public RandomSource fork() { return new LegacyRandomSource(nextLong()); }
    @Override public PositionalRandomFactory forkPositional() { return new LegacyRandomSource.LegacyPositionalRandomFactory(nextLong()); }
}
