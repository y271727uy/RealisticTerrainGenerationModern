package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;

/** Freeze placement heights before this pass's own trees/crops change the heightmaps. */
public final class DecorationSurface implements FeatureWorld {
    private final FeatureWorld source;
    private final int x, z;
    private final int[] heights = new int[24 * 24];
    private double treeDensityMultiplier;
    public DecorationSurface(FeatureWorld source, ChunkPos chunk) {
        this.source = source; x = chunk.getMinBlockX(); z = chunk.getMinBlockZ();
        treeDensityMultiplier = source.treeDensityMultiplier();
        for (int dx = 0; dx < 24; dx++) for (int dz = 0; dz < 24; dz++) {
            heights[dx * 24 + dz] = source.surfaceY(x + dx, z + dz);
        }
    }
    @Override public int surfaceY(int px, int pz) {
        int dx = px - x, dz = pz - z;
        return dx >= 0 && dx < 24 && dz >= 0 && dz < 24 ? heights[dx * 24 + dz] : source.surfaceY(px, pz);
    }
    @Override public BlockState getBlockState(BlockPos p) { return source.getBlockState(p); }
    @Override public boolean setBlockState(BlockPos p, BlockState s, int f) { return source.setBlockState(p, s, f); }
    @Override public int canopyHeight(int x, int z) { return source.canopyHeight(x, z); }
    @Override public int scatterOffset() { return source.scatterOffset(); }
    @Override public int minY() { return source.minY(); }
    @Override public int maxY() { return source.maxY(); }
    @Override public boolean loaded(BlockPos p) { return source.loaded(p); }
    @Override public void checkLight(BlockPos p) { source.checkLight(p); }
    @Override public int opacity(BlockState s, BlockPos p) { return source.opacity(s, p); }
    @Override public boolean opaque(BlockState s, BlockPos p) { return source.opaque(s, p); }
    @Override public int decorationLight(BlockPos p) { return source.decorationLight(p); }
    @Override public boolean treesOnSand() { return source.treesOnSand(); }
    @Override public double treeDensityMultiplier() { return treeDensityMultiplier; }
    void treeDensityMultiplier(double value) { treeDensityMultiplier = value; }
    @Override public boolean shrubsBelowSurface() { return source.shrubsBelowSurface(); }
    @Override public boolean barkCoveredLogs() { return source.barkCoveredLogs(); }
    @Override public boolean flowerCanStay(BlockState s, BlockPos p) { return source.flowerCanStay(s, p); }
    @Override public boolean doublePlantCanStay(BlockState s, BlockPos p) { return source.doublePlantCanStay(s, p); }
    @Override public boolean smallTree(Random r, BlockPos p, BlockState log, BlockState leaves) { return source.smallTree(r, p, log, leaves); }
}
