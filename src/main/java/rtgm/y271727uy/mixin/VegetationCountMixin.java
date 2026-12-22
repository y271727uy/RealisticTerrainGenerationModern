package rtgm.y271727uy.mixin;

import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.placement.CavePlacements;
import net.minecraft.data.worldgen.placement.VegetationPlacements;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.RepeatingPlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rtgm.y271727uy.worldgen.RtgBiomeSource;
import rtgm.y271727uy.worldgen.feature.tree.TreeReplacement;
import rtgm.y271727uy.worldgen.biome.VanillaPatch;

/** Apply legacy dungeon and vegetation counts before the native modifiers scatter the candidates. */
@Mixin(RepeatingPlacement.class)
public abstract class VegetationCountMixin {
    @Inject(method = "getPositions", at = @At("HEAD"), cancellable = true)
    private void rtgm$legacyCount(PlacementContext context, RandomSource random, BlockPos origin,
                                 CallbackInfoReturnable<Stream<BlockPos>> ci) {
        if (!((Object) this instanceof CountPlacement) || !(context.generator().getBiomeSource() instanceof RtgBiomeSource source)) {
            return;
        }
        var feature = context.topFeature().orElse(null);
        if (feature == null) return;
        var registry = context.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        boolean deepRoom = registry.get(CavePlacements.MONSTER_ROOM_DEEP) == feature;
        if (deepRoom || registry.get(CavePlacements.MONSTER_ROOM) == feature) {
            int count = source.decorationSettings().dungeons().attempts(deepRoom);
            ci.setReturnValue(IntStream.range(0, count).mapToObj(i -> origin));
            return;
        }
        boolean jungleTrees = registry.get(VegetationPlacements.TREES_JUNGLE) == feature;
        boolean jungleGrass = registry.get(VegetationPlacements.PATCH_GRASS_JUNGLE) == feature;
        boolean forestGrass = registry.get(VegetationPlacements.PATCH_GRASS_FOREST) == feature;
        if (!jungleTrees && !jungleGrass && !forestGrass) return;
        var biome = TreeReplacement.decorationBiome(context.getLevel(), context.generator(), origin.offset(8, 0, 8));
        if (biome == null) return;
        int count = biome.patchCount(jungleTrees ? VanillaPatch.JUNGLE_TREES
                : jungleGrass ? VanillaPatch.JUNGLE_GRASS : VanillaPatch.FOREST_GRASS, random);
        if (count < 0) return;
        ci.setReturnValue(IntStream.range(0, count).mapToObj(i -> origin));
    }
}
