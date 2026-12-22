package rtgm.y271727uy.worldgen.feature;

import java.util.Random;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;

/** RTGC crop patch: soil ring, random offsets, moisture and age retain source order. */
public final class WorldGenCrops {

    private static boolean cropSoil(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.PODZOL);
    }
    private final Block farmType;
    private final int farmSize;
    private final int farmDensity;
    private final int farmHeight;
    private final boolean farmWater;

    /*
     * 0 = potatoes, 1 = carrots, 2 = beetroot, 3 = wheat
     */
    public WorldGenCrops(int type, int size, int density, int height, Boolean water) {

        farmType = type == 0 ? Blocks.POTATOES : type == 1 ? Blocks.CARROTS : type == 2 ? Blocks.BEETROOTS : Blocks.WHEAT;
        farmSize = size;
        farmDensity = density;
        farmHeight = height;
        farmWater = water;
    }

    public boolean generate(FeatureWorld world, Random rand, BlockPos blockPos) {

        return this.generate(world, rand, blockPos.getX(), blockPos.getY(), blockPos.getZ());
    }

    public boolean generate(FeatureWorld world, Random rand, int x, int y, int z) {

        BlockState b;
        while (y > world.minY()) {
            b = world.getBlockState(new BlockPos(x, y, z));
            if (!world.getBlockState(new BlockPos(x, y, z)).isAir() || b.is(net.minecraft.tags.BlockTags.LEAVES)) {
                break;
            }
            y--;
        }

        b = world.getBlockState(new BlockPos(x, y, z));
        if (!cropSoil(b)) {
            return false;
        }

        for (int j = 0; j < 4; j++) {
            b = world.getBlockState(new BlockPos(j == 0 ? x - 1 : j == 1 ? x + 1 : x, y, j == 2 ? z - 1 : j == 3 ? z + 1 : z));
            if (!FeatureWorld.soil(b)) {
                return false;
            }
        }

        int maxGrowth = ((CropBlock) farmType).getMaxAge() + 1;

        int rx, ry, rz;
        for (int i = 0; i < farmDensity; i++) {
            rx = rand.nextInt(farmSize) - 2;
            ry = rand.nextInt(farmHeight) - 1;
            rz = rand.nextInt(farmSize) - 2;
            b = world.getBlockState(new BlockPos(x + rx, y + ry, z + rz));

            if ((cropSoil(b)) && world.getBlockState(new BlockPos(x + rx, y + ry + 1, z + rz)).isAir()) {
                world.setBlockState(new BlockPos(x + rx, y + ry, z + rz), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, rand.nextInt(8)), 2);
                world.setBlockState(new BlockPos(x + rx, y + ry + 1, z + rz), ((CropBlock) farmType).getStateForAge(rand.nextInt(maxGrowth)), 2);
            }
        }
        if (farmWater == true) {
            world.setBlockState(new BlockPos(x, y, z), Blocks.WATER.defaultBlockState(), 2);
        }
        return true;
    }
}
