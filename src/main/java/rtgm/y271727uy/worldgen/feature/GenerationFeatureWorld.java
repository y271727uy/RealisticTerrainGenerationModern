package rtgm.y271727uy.worldgen.feature;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import rtgm.y271727uy.worldgen.DecorationSettings;

/** WorldGenRegion retains responsibility for chunk access and the writable neighborhood. */
public final class GenerationFeatureWorld implements FeatureWorld {
    /** RTGM's own small trees, which must not be mistaken for native vegetation. */
    public static final net.minecraft.world.level.levelgen.feature.TreeFeature SMALL_TREE =
            new net.minecraft.world.level.levelgen.feature.TreeFeature(net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration.CODEC);
    private final WorldGenLevel level;
    private final DecorationSettings settings;
    private final Set<BlockPos> leaves = new LinkedHashSet<>();
    private final Set<BlockPos> doublePlants = new LinkedHashSet<>();

    public GenerationFeatureWorld(WorldGenLevel level) { this(level, DecorationSettings.DEFAULT); }

    public GenerationFeatureWorld(WorldGenLevel level, DecorationSettings settings) {
        this.level = level;
        this.settings = settings;
    }

    @Override public boolean treesOnSand() { return settings.treesCanGenerateOnSand(); }
    @Override public boolean shrubsBelowSurface() { return settings.shrubsBelowSurface(); }
    @Override public boolean barkCoveredLogs() { return settings.barkCoveredLogs(); }

    @Override public boolean smallTree(java.util.Random random, BlockPos pos, BlockState log, BlockState foliage) {
        var config = new net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration.TreeConfigurationBuilder(
                net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider.simple(log),
                new net.minecraft.world.level.levelgen.feature.trunkplacers.StraightTrunkPlacer(4, 2, 0),
                net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider.simple(foliage),
                new net.minecraft.world.level.levelgen.feature.foliageplacers.BlobFoliagePlacer(
                        net.minecraft.util.valueproviders.ConstantInt.of(2), net.minecraft.util.valueproviders.ConstantInt.of(0), 3),
                new net.minecraft.world.level.levelgen.feature.featuresize.TwoLayersFeatureSize(1, 0, 1)).ignoreVines().build();
        if (FeatureWorld.soil(level.getBlockState(pos))) pos = pos.above();
        return SMALL_TREE.place(new net.minecraft.world.level.levelgen.feature.FeaturePlaceContext<>(java.util.Optional.empty(),
                level, level.getLevel().getChunkSource().getGenerator(), new LegacyFeatureRandom(random), pos, config));
    }
    @Override public int minY() { return level.getMinBuildHeight(); }
    @Override public int maxY() { return level.getMaxBuildHeight(); }
    @Override public boolean loaded(BlockPos pos) { return level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4); }
    @Override public boolean opaque(BlockState state, BlockPos pos) { return state.isSolidRender(level, pos); }
    @Override public int opacity(BlockState state, BlockPos pos) {
        int value = state.getLightBlock(level, pos);
        return value == 15 ? 255 : value;
    }

    @Override public BlockState getBlockState(BlockPos pos) {
        return loaded(pos) ? level.getBlockState(pos) : Blocks.AIR.defaultBlockState();
    }
    @Override public boolean flowerCanStay(BlockState state, BlockPos pos) {
        if (!state.canSurvive(level, pos)) return false;
        return (lightingReady(pos) && level.getRawBrightness(pos, 0) >= 8) || skyLightBeforeLighting(pos) >= 8;
    }

    @Override public int decorationLight(BlockPos pos) {
        // FEATURES precedes light initialization. Estimate direct sky light until LIGHT is available.
        return lightingReady(pos) ? level.getRawBrightness(pos, 0) : skyLightBeforeLighting(pos);
    }

    @Override public boolean doublePlantCanStay(BlockState state, BlockPos pos) {
        return state.canSurvive(level, pos);
    }

    private boolean lightingReady(BlockPos pos) {
        return level.getChunk(pos).getStatus().isOrAfter(net.minecraft.world.level.chunk.ChunkStatus.LIGHT);
    }

    @Override public boolean setBlockState(BlockPos pos, BlockState state, int flags) {
        if (level.isOutsideBuildHeight(pos) || !loaded(pos)) return false;
        boolean placed = level.setBlock(pos, state, 2);
        if (placed && state.hasProperty(LeavesBlock.DISTANCE)) leaves.add(pos.immutable());
        if (placed && state.getBlock() instanceof DoublePlantBlock) doublePlants.add(pos.immutable());
        return placed;
    }

    @Override public int surfaceY(int x, int z) {
        // Legacy noise heights named the top solid block, rather than first air.
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
    }

    @Override public int canopyHeight(int x, int z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
    }

    public void finishLeaves() { updateLeafDistances(this, leaves); }

    public void finishPlants() {
        // Later RTG trees and logs can replace one half before neighbor updates run.
        for (BlockPos pos : doublePlants) {
            BlockState state = getBlockState(pos);
            if (!(state.getBlock() instanceof DoublePlantBlock)) continue;
            boolean lower = state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER;
            BlockState other = getBlockState(lower ? pos.above() : pos.below());
            if (!other.is(state.getBlock()) || other.getValue(DoublePlantBlock.HALF) == state.getValue(DoublePlantBlock.HALF)
                    || (lower && !doublePlantCanStay(state, pos))) {
                setBlockState(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }
    }

    /** Modern decay uses log distance; the old CHECK_DECAY flag has no direct counterpart. */
    public static void updateLeafDistances(FeatureWorld world, Set<BlockPos> leaves) {
        for (int pass = 0; pass < 7; pass++) {
            boolean changed = false;
            for (BlockPos pos : leaves) {
                BlockState state = world.getBlockState(pos);
                if (!state.hasProperty(LeavesBlock.DISTANCE)) continue;
                int distance = 7;
                for (Direction direction : Direction.values()) {
                    BlockState neighbor = world.getBlockState(pos.relative(direction));
                    if (neighbor.is(BlockTags.LOGS)) { distance = 1; break; }
                    if (neighbor.hasProperty(LeavesBlock.DISTANCE)) {
                        distance = Math.min(distance, neighbor.getValue(LeavesBlock.DISTANCE) + 1);
                    }
                }
                if (distance != state.getValue(LeavesBlock.DISTANCE)) {
                    world.setBlockState(pos, state.setValue(LeavesBlock.DISTANCE, distance), 2);
                    changed = true;
                }
            }
            if (!changed) break;
        }
        // Legacy shrubs start with CHECK_DECAY=false, including buried trunks
        // whose leaf chain is interrupted by soil. Keep that initial non-decaying
        // state without making the leaves permanently persistent. Later neighbor
        // changes use the normal modern distance/decay update.
        for (BlockPos pos : leaves) {
            BlockState state = world.getBlockState(pos);
            if (state.hasProperty(LeavesBlock.DISTANCE) && state.getValue(LeavesBlock.DISTANCE) == 7) {
                world.setBlockState(pos, state.setValue(LeavesBlock.DISTANCE, 6), 2);
            }
        }
    }
}
