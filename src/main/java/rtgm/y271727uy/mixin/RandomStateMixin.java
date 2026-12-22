package rtgm.y271727uy.mixin;

import net.minecraft.core.HolderGetter;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import rtgm.y271727uy.worldgen.TerrainAccess;
import rtgm.y271727uy.worldgen.TerrainHeight;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.TerrainSolid;
import rtgm.y271727uy.worldgen.ClimateRidges;
import rtgm.y271727uy.worldgen.LayoutContinents;

/** Bind RTGC noise while the vanilla router is wired, before climate sampler creation. */
@Mixin(RandomState.class)
public abstract class RandomStateMixin implements TerrainAccess.Bound {
    @Unique private TerrainNoise rtgm$terrain;

    @Override public TerrainNoise rtgm$terrain() { return rtgm$terrain; }

    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/NoiseRouter;mapAll(Lnet/minecraft/world/level/levelgen/DensityFunction$Visitor;)Lnet/minecraft/world/level/levelgen/NoiseRouter;"))
    private NoiseRouter rtgm$seedTerrain(NoiseRouter router, DensityFunction.Visitor vanilla,
                                        NoiseGeneratorSettings settings,
                                        HolderGetter<NormalNoise.NoiseParameters> noises, long seed) {
        // Lazily allocate: ordinary presets must not pay for RTGC permutation tables.
        TerrainNoise[] bank = new TerrainNoise[1];
        TerrainNoise[] bound = new TerrainNoise[1];
        NoiseRouter seeded = router.mapAll(new DensityFunction.Visitor() {
            @Override
            public DensityFunction apply(DensityFunction function) {
                DensityFunction wired = vanilla.apply(function);
                if (wired instanceof TerrainHeight terrain) {
                    if (bank[0] == null) bank[0] = new TerrainNoise(seed);
                    return terrain.withNoise(bank[0]);
                }
                if (wired instanceof TerrainSolid) {
                    if (bank[0] == null) bank[0] = new TerrainNoise(seed);
                    return new TerrainSolid(bank[0]);
                }
                if (wired instanceof ClimateRidges ridges) {
                    if (bank[0] == null) bank[0] = new TerrainNoise(seed);
                    bound[0] = bank[0];
                    return new ClimateRidges(ridges.input(), bank[0]);
                }
                if (wired instanceof LayoutContinents) {
                    if (bank[0] == null) bank[0] = new TerrainNoise(seed);
                    return new LayoutContinents(bank[0]);
                }
                return wired;
            }

            @Override
            public DensityFunction.NoiseHolder visitNoise(DensityFunction.NoiseHolder noise) {
                return vanilla.visitNoise(noise);
            }
        });
        rtgm$terrain = bound[0];
        return seeded;
    }
}
