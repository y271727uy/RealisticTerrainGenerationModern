package rtgm.y271727uy.mixin;

import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.SnowAndFreezeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rtgm.y271727uy.worldgen.RtgBiomeSource;

@Mixin(SnowAndFreezeFeature.class)
public abstract class SnowAndFreezeFeatureMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void rtgm$deferFrost(FeaturePlaceContext<NoneFeatureConfiguration> context, CallbackInfoReturnable<Boolean> ci) {
        if (context.level() instanceof WorldGenRegion && context.chunkGenerator().getBiomeSource() instanceof RtgBiomeSource) {
            ci.setReturnValue(false);
        }
    }
}
