package rtgm.y271727uy.worldgen.feature;

import java.util.Collection;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;

/** RTGC WorldGenBlob: three overlapping lobes, writing only replaceable blocks. */
public final class WorldGenBlob {
    private final BlockState blobBlock;
    private final int blobSize;
    private final Collection<Block> validGroundBlocks;
    private final boolean allowInWater;

    public WorldGenBlob(BlockState block, int size, Collection<Block> validGroundBlocks, boolean allowInWater) {
        this.blobBlock = block;
        this.blobSize = size;
        this.validGroundBlocks = List.copyOf(validGroundBlocks);
        this.allowInWater = allowInWater;
    }

    public boolean generate(FeatureWorld world, Random random, BlockPos pos) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        BlockPos.MutableBlockPos ground = pos.mutable();
        while (true) {
            ground.move(net.minecraft.core.Direction.DOWN);
            if (ground.getY() <= world.minY() + 3) return false;
            BlockState state = world.getBlockState(ground);
            if (!state.isAir()) {
                if (!allowInWater && waterAround(world, ground)) return false;
                if (validGroundBlocks.contains(state.getBlock())) break;
            }
            --y;
        }
        for (int lobe = 0; blobSize >= 0 && lobe < 3; lobe++) {
            int sizeX = blobSize + random.nextInt(2);
            int sizeY = blobSize + random.nextInt(2);
            int sizeZ = blobSize + random.nextInt(2);
            float radius = (sizeX + sizeY + sizeZ) * 0.333F + 0.5F;
            for (int bx = x - sizeX; bx <= x + sizeX; bx++) {
                for (int bz = z - sizeZ; bz <= z + sizeZ; bz++) {
                    for (int by = y - sizeY; by <= y + sizeY; by++) {
                        float dx = bx - x, dz = bz - z, dy = by - y;
                        if (dx * dx + dz * dz + dy * dy <= radius * radius) {
                            placeBoulderBlock(world, new BlockPos(bx, by, bz));
                        }
                    }
                }
            }
            x += -(blobSize + 1) + random.nextInt(2 + blobSize * 2);
            z += -(blobSize + 1) + random.nextInt(2 + blobSize * 2);
            y -= random.nextInt(2);
        }
        return true;
    }

    private static boolean waterAround(FeatureWorld world, BlockPos pos) {
        // Source tests the center explicitly, then BlockUtil's radius-one horizontal ring.
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            if (world.getBlockState(pos.offset(x, 0, z)).is(Blocks.WATER)) return true;
        }
        return false;
    }

    private void placeBoulderBlock(FeatureWorld world, BlockPos pos) {
        if (pos.getY() < world.minY() || pos.getY() >= world.maxY()) return;
        if (!replaceable(world.getBlockState(pos))) return;
        world.setBlockState(pos, blobBlock, 2);
        BlockPos above = pos.above();
        if (above.getY() < world.maxY() && world.getBlockState(above).getBlock() instanceof DoublePlantBlock) {
            world.setBlockState(above, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    private static boolean replaceable(BlockState state) {
        // 1.12 Forge's material default plus the vanilla block overrides. Modern
        // canBeReplaced also permits liquids and has different snow semantics.
        return state.isAir() || state.is(Blocks.VINE) || state.is(Blocks.DEAD_BUSH)
                || state.is(Blocks.GRASS) || state.is(Blocks.FERN)
                || state.is(Blocks.TALL_GRASS) || state.is(Blocks.LARGE_FERN)
                || (state.is(Blocks.SNOW) && state.getValue(SnowLayerBlock.LAYERS) == 1);
    }
}
