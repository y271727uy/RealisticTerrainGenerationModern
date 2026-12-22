package rtgm.y271727uy.mixin;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rtgm.y271727uy.worldgen.RtgBiomeSource;

@Mixin(ChunkGenerator.class)
public abstract class StructureGenerationMixin {
    @Inject(method = "tryGenerateStructure", at = @At("HEAD"), cancellable = true)
    private void rtgm$filterStructure(StructureSet.StructureSelectionEntry entry, StructureManager manager,
                                      RegistryAccess registries, RandomState randomState, StructureTemplateManager templates,
                                      long seed, ChunkAccess chunk, ChunkPos chunkPos, SectionPos section,
                                      CallbackInfoReturnable<Boolean> ci) {
        if (((ChunkGenerator) (Object) this).getBiomeSource() instanceof RtgBiomeSource source
                && !source.structureSettings().allows(entry.structure())) ci.setReturnValue(false);
    }
}
