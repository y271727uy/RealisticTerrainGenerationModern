package rtgm.y271727uy.worldgen.feature;

import static rtgm.y271727uy.worldgen.feature.LakeShape.HEIGHT;
import static rtgm.y271727uy.worldgen.feature.LakeShape.LIQUID_HEIGHT;
import static rtgm.y271727uy.worldgen.feature.LakeShape.WIDTH;
import static rtgm.y271727uy.worldgen.feature.LakeShape.boundary;
import static rtgm.y271727uy.worldgen.feature.LakeShape.index;

import java.util.Random;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** RTGC's WorldGenPond, leveled against the surrounding shoreline. */
final class SurfacePond {
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private SurfacePond() {}

    static boolean place(FeatureWorld world, Random random, BlockPos center, Function<BlockPos, BlockState> bankMaterial) {
        return place(world, random, center, WATER, bankMaterial);
    }

    static boolean place(FeatureWorld world, Random random, BlockPos center, BlockState liquid,
                         Function<BlockPos, BlockState> bankMaterial) {
        int originX = center.getX() - 8;
        int originZ = center.getZ() - 8;
        int searchY = center.getY();
        while (searchY > world.minY() + 5 && world.getBlockState(new BlockPos(originX, searchY, originZ)).isAir()) searchY--;
        if (searchY <= world.minY() + 4) return false;

        boolean[] mask = LakeShape.create(random);
        boolean[][] wet = new boolean[WIDTH][WIDTH];
        boolean[][] shore = new boolean[WIDTH][WIDTH];
        for (int x = 1; x < WIDTH - 1; x++) {
            for (int z = 1; z < WIDTH - 1; z++) {
                for (int y = 1; y < LIQUID_HEIGHT; y++) wet[x][z] |= mask[index(x, z, y)];
            }
        }

        int waterLevel = world.maxY();
        for (int x = 1; x < WIDTH - 2; x++) {
            for (int z = 1; z < WIDTH - 2; z++) {
                if (wet[x][z] || !(wet[x - 1][z] || wet[x + 1][z] || wet[x][z - 1] || wet[x][z + 1])) continue;
                shore[x][z] = true;
                waterLevel = Math.min(waterLevel, world.firstAirY(originX + x, originZ + z));
            }
        }
        int bottom = waterLevel - LIQUID_HEIGHT;
        if (bottom < world.minY() || waterLevel + LIQUID_HEIGHT > world.maxY()) return false;

        boolean lava = liquid.is(Blocks.LAVA);
        var cursor = new BlockPos.MutableBlockPos();
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < WIDTH; z++) {
                if (wet[x][z] && world.firstAirY(originX + x, originZ + z) > waterLevel + LIQUID_HEIGHT) return false;
                for (int y = 0; y < HEIGHT; y++) {
                    boolean edge = boundary(mask, x, z, y);
                    boolean carved = y < LIQUID_HEIGHT ? mask[index(x, z, y)] : wet[x][z];
                    if (!edge && !carved) continue;
                    var state = world.getBlockState(cursor.set(originX + x, bottom + y, originZ + z));
                    boolean differentFluid = !state.getFluidState().isEmpty() && state != liquid;
                    if (carved && (!world.loaded(cursor) || state.hasBlockEntity() || state.is(BlockTags.FEATURES_CANNOT_REPLACE)
                            || (lava && differentFluid)))
                        return false;
                    if (edge && (y >= LIQUID_HEIGHT ? !state.getFluidState().isEmpty() : !state.blocksMotion() && state != liquid))
                        return false;
                }
            }
        }

        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < WIDTH; z++) {
                int blockX = originX + x;
                int blockZ = originZ + z;
                for (int y = 0; y < HEIGHT; y++) {
                    cursor.set(blockX, bottom + y, blockZ);
                    if (y < LIQUID_HEIGHT && mask[index(x, z, y)]) world.setBlockState(cursor, liquid, 2);
                    if (y >= LIQUID_HEIGHT && wet[x][z]) world.setBlockState(cursor, AIR, 2);
                }
            }
        }
        if (lava) LakeShape.lineLavaBasin(world, random, new BlockPos(originX, bottom, originZ), mask);

        for (int x = 1; x < WIDTH - 1; x++) {
            for (int z = 1; z < WIDTH - 1; z++) {
                int blockX = originX + x;
                int blockZ = originZ + z;
                for (int y = LIQUID_HEIGHT; y < HEIGHT; y++) {
                    if (!mask[index(x, z, y)]) continue;
                    cursor.set(blockX, bottom + y - 1, blockZ);
                    if (world.getBlockState(cursor).is(Blocks.DIRT) && world.decorationLight(cursor.above()) > 0) {
                        world.setBlockState(cursor, bankMaterial.apply(cursor), 2);
                    }
                }
                if (!shore[x][z]) continue;
                int shoreY = world.firstAirY(blockX, blockZ) - 1;
                if (shoreY >= waterLevel) {
                    cursor.set(blockX, shoreY, blockZ);
                    var oldTop = world.getBlockState(cursor);
                    var oldBelow = world.getBlockState(cursor.below());
                    if (oldTop.hasBlockEntity() || oldBelow.hasBlockEntity() || oldTop.is(BlockTags.FEATURES_CANNOT_REPLACE)
                            || oldBelow.is(BlockTags.FEATURES_CANNOT_REPLACE)) continue;
                    var top = bankMaterial.apply(cursor);
                    world.setBlockState(cursor, AIR, 2);
                    world.setBlockState(cursor.below(), top, 2);
                }
            }
        }
        return true;
    }
}
