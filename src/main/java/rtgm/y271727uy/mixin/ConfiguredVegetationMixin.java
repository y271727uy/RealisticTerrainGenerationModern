package rtgm.y271727uy.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.VegetationFeatures;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rtgm.y271727uy.worldgen.feature.tree.TreeReplacement;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;

/** Scope native configured feature replacements to the migrated RTGM profiles. */
@Mixin(ConfiguredFeature.class)
public abstract class ConfiguredVegetationMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void rtgm$replaceVegetation(WorldGenLevel level, ChunkGenerator generator, RandomSource random,
                                       BlockPos origin, CallbackInfoReturnable<Boolean> ci) {
        var configured = (ConfiguredFeature<?, ?>) (Object) this;
        var feature = configured.feature();
        if (feature != Feature.SIMPLE_RANDOM_SELECTOR && feature != Feature.RANDOM_SELECTOR
                && feature != Feature.RANDOM_PATCH && feature != Feature.FLOWER) return;
        var registry = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        if (feature == Feature.SIMPLE_RANDOM_SELECTOR && registry.get(VegetationFeatures.FOREST_FLOWERS) == configured
                && TreeReplacement.replaces(level, generator, origin, VanillaVegetation.TALL_FLOWERS)) ci.setReturnValue(false);
        if (feature == Feature.RANDOM_SELECTOR && registry.get(VegetationFeatures.DARK_FOREST_VEGETATION) == configured
                && TreeReplacement.replaces(level, generator, origin, VanillaVegetation.DARK_FOREST_TREES)) ci.setReturnValue(false);
        if (feature == Feature.RANDOM_SELECTOR && registry.get(VegetationFeatures.MANGROVE_VEGETATION) == configured
                && TreeReplacement.replaces(level, generator, origin, VanillaVegetation.MANGROVE_TREES)) {
            ci.setReturnValue(false);
        }
        boolean savannaTree = feature == Feature.RANDOM_SELECTOR && registry.get(VegetationFeatures.TREES_SAVANNA) == configured;
        boolean savannaFlower = feature == Feature.FLOWER && registry.get(VegetationFeatures.FLOWER_DEFAULT) == configured;
        if ((savannaTree || savannaFlower)
                && TreeReplacement.replaces(level, generator, origin,
                savannaTree ? VanillaVegetation.SAVANNA_TREES : VanillaVegetation.DEFAULT_FLOWERS)) {
            ci.setReturnValue(false);
        }
        if (feature == Feature.RANDOM_PATCH) {
            boolean cactus = registry.get(VegetationFeatures.PATCH_CACTUS) == configured;
            boolean grass = registry.get(VegetationFeatures.PATCH_GRASS) == configured
                    || registry.get(VegetationFeatures.PATCH_TALL_GRASS) == configured;
            if ((cactus || grass) && TreeReplacement.replaces(level, generator, origin,
                    cactus ? VanillaVegetation.CACTUS : VanillaVegetation.GRASS)) {
                ci.setReturnValue(false);
            }
        }
    }
}
