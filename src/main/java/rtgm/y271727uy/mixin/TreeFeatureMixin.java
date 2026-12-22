package rtgm.y271727uy.mixin;

import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.tree.TreeReplacement;

@Mixin(TreeFeature.class)
public abstract class TreeFeatureMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void rtgm$replaceMigratedTrees(FeaturePlaceContext<TreeConfiguration> context, CallbackInfoReturnable<Boolean> ci) {
        // Subclasses included: Biomes O' Plenty registers its own TreeFeature types.
        if ((Object) this != rtgm.y271727uy.worldgen.feature.GenerationFeatureWorld.SMALL_TREE
                && TreeReplacement.replaces(context.level(), context.chunkGenerator(), context.origin(), VanillaVegetation.TREES)) ci.setReturnValue(false);
    }
}
