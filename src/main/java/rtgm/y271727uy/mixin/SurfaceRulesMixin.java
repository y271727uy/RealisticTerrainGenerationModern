package rtgm.y271727uy.mixin;

import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import rtgm.y271727uy.worldgen.RtgBiomeSource;
import rtgm.y271727uy.worldgen.compat.ModSurfaceRules;

/**
 * Picks the surface rules of RTGM worlds. Applied before Citadel (priority 500), which merges its own rules into the
 * same arguments and keeps the first result: it has to add to these rules, not hide them behind a changed copy.
 */
@Mixin(value = NoiseBasedChunkGenerator.class, priority = 400)
public abstract class SurfaceRulesMixin {
    @ModifyArg(method = "buildSurface(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/WorldGenerationContext;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/biome/BiomeManager;Lnet/minecraft/core/Registry;Lnet/minecraft/world/level/levelgen/blending/Blender;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/SurfaceSystem;buildSurface(Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/biome/BiomeManager;Lnet/minecraft/core/Registry;ZLnet/minecraft/world/level/levelgen/WorldGenerationContext;Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/NoiseChunk;Lnet/minecraft/world/level/levelgen/SurfaceRules$RuleSource;)V"),
            index = 7)
    private SurfaceRules.RuleSource rtgm$surfaceRules(SurfaceRules.RuleSource rules) { return rtgm$modRules(rules); }

    /** Carvers regrow the top block with these rules, and may run first when a saved chunk resumes. */
    @ModifyArg(method = "applyCarvers", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/carver/CarvingContext;<init>(Lnet/minecraft/world/level/levelgen/NoiseBasedChunkGenerator;Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/level/LevelHeightAccessor;Lnet/minecraft/world/level/levelgen/NoiseChunk;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/levelgen/SurfaceRules$RuleSource;)V"),
            index = 5)
    private SurfaceRules.RuleSource rtgm$carverRules(SurfaceRules.RuleSource rules) { return rtgm$modRules(rules); }

    @Unique
    private SurfaceRules.RuleSource rtgm$modRules(SurfaceRules.RuleSource rules) {
        return ((NoiseBasedChunkGenerator) (Object) this).getBiomeSource() instanceof RtgBiomeSource
                ? ModSurfaceRules.orElse(rules) : rules;
    }
}
