package rtgm.y271727uy.mixin;

import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.RandomPatchFeature;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.tree.TreeReplacement;

/** Gate native flower patches where RTG runs the source's own flower batches. */
@Mixin(RandomPatchFeature.class)
public abstract class FlowerFeatureMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void rtgm$replaceFlowers(FeaturePlaceContext<RandomPatchConfiguration> context,
                                         CallbackInfoReturnable<Boolean> ci) {
        if ((Object) this == Feature.FLOWER
                && TreeReplacement.replaces(context.level(), context.chunkGenerator(), context.origin(), VanillaVegetation.FLOWERS)) {
            ci.setReturnValue(false);
        }
    }
}
