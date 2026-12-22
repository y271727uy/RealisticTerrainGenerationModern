package rtgm.y271727uy.mixin;

import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import rtgm.y271727uy.worldgen.feature.DecorationPassState;

@Mixin(ChunkAccess.class)
public abstract class ChunkDecorationStateMixin implements DecorationPassState {
    @Unique private boolean rtgm$pondsPlaced;
    @Unique private boolean rtgm$decorationPlaced;
    @Override public boolean rtgm$pondsPlaced() { return rtgm$pondsPlaced; }
    @Override public void rtgm$pondsPlaced(boolean value) { rtgm$pondsPlaced = value; }
    @Override public boolean rtgm$decorationPlaced() { return rtgm$decorationPlaced; }
    @Override public void rtgm$decorationPlaced(boolean value) { rtgm$decorationPlaced = value; }
}
