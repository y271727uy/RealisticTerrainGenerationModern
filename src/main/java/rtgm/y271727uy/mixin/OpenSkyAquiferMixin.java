package rtgm.y271727uy.mixin;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rtgm.y271727uy.worldgen.TerrainAccess;
import rtgm.y271727uy.worldgen.TerrainNoise;

/** Above RTGC ground there is only air and sea. Aquifers and their stone barriers belong underground. */
@Mixin(Aquifer.NoiseBasedAquifer.class)
public abstract class OpenSkyAquiferMixin {
    @Shadow @Final private Aquifer.FluidPicker globalFluidPicker;
    @Shadow protected boolean shouldScheduleFluidUpdate;
    @Unique private TerrainNoise rtgm$terrain;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void rtgm$bindTerrain(NoiseChunk noiseChunk, ChunkPos chunkPos, NoiseRouter router,
                                  PositionalRandomFactory random, int minY, int height,
                                  Aquifer.FluidPicker fluids, CallbackInfo ci) {
        rtgm$terrain = TerrainAccess.of(router.ridges());
    }

    @Inject(method = "computeSubstance", at = @At("HEAD"), cancellable = true)
    private void rtgm$openSky(DensityFunction.FunctionContext context, double substance,
                              CallbackInfoReturnable<BlockState> cir) {
        if (rtgm$terrain == null || substance > 0) return;
        int x = context.blockX(), y = context.blockY(), z = context.blockZ();
        if (y <= (int) rtgm$terrain.columns(x, z).height(x, z)) return;
        shouldScheduleFluidUpdate = false;
        cir.setReturnValue(globalFluidPicker.computeFluid(x, y, z).at(y));
    }
}
