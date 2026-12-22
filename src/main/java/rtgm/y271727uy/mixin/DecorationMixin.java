package rtgm.y271727uy.mixin;

import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rtgm.y271727uy.worldgen.TerrainAccess;
import rtgm.y271727uy.worldgen.RtgBiomeSource;
import rtgm.y271727uy.worldgen.feature.DecorationPassState;
import rtgm.y271727uy.worldgen.feature.RiverCaveVines;
import rtgm.y271727uy.worldgen.feature.RtgDecorationRandom;
import rtgm.y271727uy.worldgen.feature.WorldgenFrost;

@Mixin(ChunkGenerator.class)
public abstract class DecorationMixin {
    @Inject(method = "applyBiomeDecoration", at = @At("HEAD"))
    private void rtgm$beginDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures, CallbackInfo ci) {
        if (((ChunkGenerator) (Object) this).getBiomeSource() instanceof RtgBiomeSource) {
            var state = (DecorationPassState) chunk;
            state.rtgm$pondsPlaced(false);
            state.rtgm$decorationPlaced(false);
        }
    }

    @Redirect(method = "applyBiomeDecoration", at = @At(value = "NEW", target = "net/minecraft/world/level/levelgen/WorldgenRandom"))
    private WorldgenRandom rtgm$vegetationOrder(RandomSource source, WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        if (((ChunkGenerator) (Object) this).getBiomeSource() instanceof RtgBiomeSource biomeSource) {
            return new RtgDecorationRandom(source, level, chunk, structures, biomeSource.decorationSettings());
        }
        return new WorldgenRandom(source);
    }

    @Inject(method = "applyBiomeDecoration", at = @At("TAIL"))
    private void rtgm$decorate(WorldGenLevel level, ChunkAccess chunk, StructureManager structures, CallbackInfo ci) {
        if (((ChunkGenerator) (Object) this).getBiomeSource() instanceof RtgBiomeSource source) {
            // Empty vegetation lists still need a migrated decoration pass.
            RtgDecorationRandom.place(level, chunk, structures, source.decorationSettings());
            var terrain = TerrainAccess.of(level.getLevel().getChunkSource().randomState());
            if (terrain != null) {
                if (structures.shouldGenerateStructures()) RiverCaveVines.decorate(level, chunk.getPos());
                WorldgenFrost.decorate(level, terrain, chunk.getPos(), source.snowSettings());
            }
        }
    }
}
