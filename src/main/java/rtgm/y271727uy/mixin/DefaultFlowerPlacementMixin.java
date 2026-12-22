package rtgm.y271727uy.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.placement.VegetationPlacements;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rtgm.y271727uy.worldgen.RtgBiomeSource;
import rtgm.y271727uy.worldgen.feature.tree.TreeReplacement;

/** The regular roofed forest runs one native flower candidate per chunk. */
@Mixin(RarityFilter.class)
public abstract class DefaultFlowerPlacementMixin {
    @Inject(method = "shouldPlace", at = @At("HEAD"), cancellable = true)
    private void rtgm$darkForestFlowers(PlacementContext context, RandomSource random, BlockPos origin,
                                       CallbackInfoReturnable<Boolean> ci) {
        if (!(context.generator().getBiomeSource() instanceof RtgBiomeSource)) return;
        var feature = context.topFeature().orElse(null);
        if (feature == null || context.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                .get(VegetationPlacements.FLOWER_DEFAULT) != feature) return;
        var biome = TreeReplacement.decorationBiome(context.getLevel(), context.generator(), origin.offset(8, 0, 8));
        if (biome != null && biome.alwaysTriesDefaultFlowers()) ci.setReturnValue(true);
    }
}
