package rtgm.y271727uy.mixin;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.core.Registry;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rtgm.y271727uy.worldgen.RtgBiomeSource;
import rtgm.y271727uy.worldgen.TerrainAccess;
import rtgm.y271727uy.worldgen.surface.RtgSurfacePipeline;
import rtgm.y271727uy.worldgen.terrain.UndergroundRiver;

@Mixin(NoiseBasedChunkGenerator.class)
public abstract class SurfaceSystemMixin {
    /** Surface building never leaves its thread between the two hooks. */
    @Unique private static final ThreadLocal<RtgSurfacePipeline.Prepared> rtgm$prepared = new ThreadLocal<>();

    @Redirect(method = "applyCarvers", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/carver/ConfiguredWorldCarver;isStartChunk(Lnet/minecraft/util/RandomSource;)Z"))
    private boolean rtgm$allowCarver(ConfiguredWorldCarver<?> carver, RandomSource random) {
        var biomeSource = ((NoiseBasedChunkGenerator) (Object) this).getBiomeSource();
        if (biomeSource instanceof RtgBiomeSource source && !source.carverSettings().allows(carver.worldCarver())) return false;
        // The original list index is still used to seed every remaining carver.
        return carver.isStartChunk(random);
    }

    @Inject(method = "applyCarvers", at = @At("TAIL"))
    private void rtgm$finishLandmarks(WorldGenRegion level, long seed, RandomState random, BiomeManager biomes,
                                     StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step,
                                     CallbackInfo ci) {
        if (step != GenerationStep.Carving.AIR) return;
        var terrain = TerrainAccess.of(random);
        if (terrain != null) {
            terrain.volcanoes().generateMagma(chunk);
            terrain.lavaCaves().generate(chunk);
        }
    }

    /** A later mod may change the arguments of the vanilla pass, so the painted surface only frames it. */
    @Inject(method = "buildSurface(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/WorldGenerationContext;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/biome/BiomeManager;Lnet/minecraft/core/Registry;Lnet/minecraft/world/level/levelgen/blending/Blender;)V", at = @At("HEAD"))
    private void rtgm$prepareSurface(ChunkAccess chunk, WorldGenerationContext context, RandomState random,
                                     StructureManager structures, BiomeManager manager, Registry<Biome> biomes,
                                     Blender blender, CallbackInfo ci) {
        var terrain = TerrainAccess.of(random);
        if (terrain == null) rtgm$prepared.remove();
        else rtgm$prepared.set(RtgSurfacePipeline.prepare(chunk, terrain));
    }

    @Inject(method = "buildSurface(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/WorldGenerationContext;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/biome/BiomeManager;Lnet/minecraft/core/Registry;Lnet/minecraft/world/level/levelgen/blending/Blender;)V", at = @At("TAIL"))
    private void rtgm$paintSurface(ChunkAccess chunk, WorldGenerationContext context, RandomState random,
                                   StructureManager structures, BiomeManager manager, Registry<Biome> biomes,
                                   Blender blender, CallbackInfo ci) {
        var prepared = rtgm$prepared.get();
        if (prepared == null) return;
        rtgm$prepared.remove();
        prepared.apply();
        UndergroundRiver.carve(chunk, prepared.world());
    }

    /** Optimisers may hand the biome source a sampler that no longer reveals the terrain. */
    @Inject(method = "createBiomes", at = @At("HEAD"))
    private void rtgm$bindTerrain(Executor executor, RandomState random, Blender blender, StructureManager structures,
                                  ChunkAccess chunk, CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir) {
        if (((NoiseBasedChunkGenerator) (Object) this).getBiomeSource() instanceof RtgBiomeSource source) {
            source.bindTerrain(TerrainAccess.of(random));
        }
    }
}
