package rtgm.y271727uy.worldgen.surface;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.Surfaces;

/** Applies ported surfaces from a pre-vanilla snapshot while retaining modern bedrock and cave materials. */
public final class RtgSurfacePipeline {
    private static final SurfaceBase RIVER_BED = Surfaces.sandyMountainSnow();
    private static final SurfaceRiverOasis DESERT_RIVER = new SurfaceRiverOasis();

    public static Prepared prepare(ChunkAccess chunk, TerrainNoise world) {
        Snapshot[] columns = new Snapshot[256];
        SurfaceBase[] painters = new SurfaceBase[256];
        int originX = chunk.getPos().getMinBlockX(), originZ = chunk.getPos().getMinBlockZ();
        var landscape = world.columns(originX, originZ);
        float[] heights = new float[256];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        // Snapshots start as air, so the empty sections above the terrain need no copy.
        int highest = chunk.getHighestFilledSectionIndex();
        int filled = highest < 0 ? chunk.getMinBuildHeight()
                : SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(highest) + 1);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int index = x * 16 + z;
            heights[index] = landscape.height(x, z);
            painters[index] = landscape.riverBed(x, z) ? RIVER_BED : landscape.surface(x, z).surface();
            Snapshot column = new Snapshot(chunk.getMinBuildHeight(), chunk.getMaxBuildHeight());
            column.continuousGeology = painters[index].paintsGeology();
            for (int y = column.minY(); y < filled; y++) {
                BlockState state = chunk.getBlockState(pos.set(originX + x, y, originZ + z));
                column.states[y - column.minimum] = state;
                if (state.is(Blocks.STONE)) column.topStone = y;
            }
            columns[index] = column;
        }
        return new Prepared(world, chunk, columns, painters, heights);
    }

    public record Prepared(TerrainNoise world, ChunkAccess chunk, Snapshot[] columns,
                           SurfaceBase[] painters, float[] heights) {
        public void apply() {
            long seed = chunk.getPos().x * 341873128712L + chunk.getPos().z * 132897987541L;
            SurfaceContext context = new SurfaceContext(world, new Random(seed));
            int originX = chunk.getPos().getMinBlockX(), originZ = chunk.getPos().getMinBlockZ();
            var landscape = world.columns(originX, originZ);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int index = x * 16 + z;
                Snapshot column = columns[index];
                if (column == null) continue;
                int worldX = originX + x, worldZ = originZ + z;
                var volcano = landscape.volcano(x, z);
                boolean volcanicSurface = volcano != null && volcano.ashDepth() > 0;
                int lavaY = Integer.MIN_VALUE;
                if (volcanicSurface) {
                    column.continuousGeology = false;
                    lavaY = volcano.lavaY();
                    paintVolcanicSurface(column, x, z, volcano.ashDepth(), lavaY);
                } else {
                    boolean riverBed = landscape.riverBed(x, z);
                    float river = riverBed || landscape.surface(x, z).allowsRivers()
                            ? -world.rivers().strength(worldX, worldZ) : 0f;
                    painters[index].paintTerrain(column, worldX, worldZ, x, z, -1, context, heights, river, null);
                    if (!riverBed && landscape.surface(x, z).oasisRiverbanks()) {
                        DESERT_RIVER.paintTerrain(column, worldX, worldZ, x, z, -1, context, heights, river, null);
                    }
                }
                // Most painters affect only the outer skin because modern noise caves
                // already exist. Mesa also colors the underlying solid geology.
                int minimum = painters[index].minimumPaintY(column.minimum, column.topStone);
                int maximum = Math.min(column.maximum - 1, Math.max(column.topStone + 2, lavaY));
                for (int y = minimum; y <= maximum; y++) {
                    int offset = y - column.minimum;
                    if (!column.changed[offset]) continue;
                    pos.set(worldX, y, worldZ);
                    BlockState current = chunk.getBlockState(pos);
                    if (current.is(Blocks.BEDROCK) || current.is(Blocks.DEEPSLATE)) continue;
                    chunk.setBlockState(pos, column.states[offset], false);
                    if (volcanicSurface && column.states[offset].is(Blocks.LAVA)) chunk.markPosForPostprocessing(pos);
                }
            }
        }
    }

    private static void paintVolcanicSurface(Snapshot column, int x, int z, int thickness, int lavaY) {
        int top = Math.min(255, column.topStone);
        if (top >= 61) {
            int layers = Math.min(6, thickness);
            for (int depth = 0; depth < layers && top - depth >= column.minimum; depth++) {
                if (!column.getBlockState(x, top - depth, z).is(Blocks.STONE)) break;
                var ash = depth < 2 ? Blocks.BLACKSTONE : Blocks.BASALT;
                column.setBlockState(x, top - depth, z, ash.defaultBlockState());
            }
        }

        int poolY = Math.min(column.maximum - 1, lavaY);
        if (poolY <= column.minimum) return;
        int floor = Math.min(255, column.maximum - 1);
        while (floor > column.minimum) {
            var state = column.getBlockState(x, floor, z);
            if (!state.isAir() && !state.is(Blocks.WATER) && !state.is(Blocks.LAVA)) break;
            floor--;
        }
        if (floor >= poolY) return;
        column.setBlockState(x, floor, z, Blocks.OBSIDIAN.defaultBlockState());
        for (int y = floor + 1; y <= poolY; y++) {
            column.setBlockState(x, y, z, Blocks.LAVA.defaultBlockState());
        }
    }

    public static final class Snapshot implements SurfaceColumn {
        private final int minimum, maximum;
        private final BlockState[] states;
        private final boolean[] changed;
        private int topStone;
        private boolean continuousGeology;

        public Snapshot(int minimum, int maximum) {
            this.minimum = minimum;
            this.maximum = maximum;
            states = new BlockState[maximum - minimum];
            changed = new boolean[states.length];
            java.util.Arrays.fill(states, Blocks.AIR.defaultBlockState());
            topStone = minimum - 1;
        }

        @Override public int minY() { return minimum; }
        @Override public int maxY() { return maximum; }
        private boolean originalVoid(int y) {
            BlockState state = states[y - minimum];
            return continuousGeology && y <= topStone
                    && (state.isAir() || state.is(Blocks.WATER) || state.is(Blocks.LAVA));
        }

        @Override public BlockState getBlockState(int x, int y, int z) {
            // Mesa's strata existed before old cave carving. Count cave/aquifer
            // voids as solid while painting, but never write over those voids.
            return originalVoid(y) ? Blocks.STONE.defaultBlockState() : states[y - minimum];
        }
        @Override public void setBlockState(int x, int y, int z, BlockState state) {
            if (originalVoid(y)) return;
            states[y - minimum] = state;
            changed[y - minimum] = true;
        }
    }
}
