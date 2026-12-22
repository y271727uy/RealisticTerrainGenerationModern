package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** The 1.12 giant jungle tree used by RTGC's WORLDGEN decoration. */
public final class WorldGenMegaJungleRTG {
    private static final BlockState LOG = Blocks.JUNGLE_LOG.defaultBlockState();
    private static final BlockState LEAVES = Blocks.JUNGLE_LEAVES.defaultBlockState();

    private WorldGenMegaJungleRTG() {}

    public static boolean generate(FeatureWorld world, Random random, BlockPos origin) {
        int height = 10 + random.nextInt(3) + random.nextInt(27);
        if (!hasSpace(world, origin, height)) return false;

        BlockPos ground = origin.below();
        BlockState soil = world.getBlockState(ground);
        if (!soil.is(Blocks.GRASS_BLOCK) && !VanillaTreePlacement.dirt(soil)) return false;
        VanillaTreePlacement.prepareSoil(world, ground);
        VanillaTreePlacement.prepareSoil(world, ground.east());
        VanillaTreePlacement.prepareSoil(world, ground.south());
        VanillaTreePlacement.prepareSoil(world, ground.south().east());

        for (int layer = -2; layer <= 0; layer++) {
            growLeaves(world, origin.above(height + layer), 3 - layer, true);
        }
        int branchY = height - 2 - random.nextInt(4);
        while (branchY > height / 2) {
            float angle = random.nextFloat() * ((float) Math.PI * 2f);
            float xStep = Mth.cos(angle);
            float zStep = Mth.sin(angle);
            BlockPos tip = origin;
            for (int step = 0; step < 5; step++) {
                tip = origin.offset((int) (1.5f + xStep * step), branchY - 3 + step / 2,
                        (int) (1.5f + zStep * step));
                world.setBlockState(tip, LOG, 2);
            }
            int depth = 1 + random.nextInt(2);
            for (int layer = -depth; layer <= 0; layer++) {
                growLeaves(world, tip.atY(origin.getY() + branchY + layer), 1 - layer, false);
            }
            branchY -= 2 + random.nextInt(4);
        }

        for (int y = 0; y < height; y++) {
            BlockPos trunk = origin.above(y);
            growTrunk(world, random, trunk, y > 0, Direction.WEST, Direction.NORTH);
            if (y == height - 1) break;
            growTrunk(world, random, trunk.east(), y > 0, Direction.EAST, Direction.NORTH);
            growTrunk(world, random, trunk.south().east(), y > 0, Direction.EAST, Direction.SOUTH);
            growTrunk(world, random, trunk.south(), y > 0, Direction.WEST, Direction.SOUTH);
        }
        return true;
    }

    private static boolean hasSpace(FeatureWorld world, BlockPos origin, int height) {
        if (origin.getY() < world.minY() + 2 || origin.getY() + height + 1 >= world.maxY()) return false;
        for (int y = 0; y <= height + 1; y++) {
            int radius = y == 0 ? 1 : 2;
            for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
                BlockPos pos = origin.offset(x, y, z);
                if (!world.loaded(pos) || !VanillaTreePlacement.replaceable(world.getBlockState(pos))) return false;
            }
        }
        return true;
    }

    private static void growLeaves(FeatureWorld world, BlockPos center, int radius, boolean wideTrunk) {
        int far = radius + (wideTrunk ? 1 : 0);
        for (int x = -radius; x <= far; x++) for (int z = -radius; z <= far; z++) {
            // The top crown is the union of circles about the four trunk columns.
            int dx = wideTrunk && x > 0 ? x - 1 : x;
            int dz = wideTrunk && z > 0 ? z - 1 : z;
            if (dx * dx + dz * dz > radius * radius) continue;
            BlockPos pos = center.offset(x, 0, z);
            BlockState state = world.getBlockState(pos);
            if (state.isAir() || state.is(BlockTags.LEAVES)) world.setBlockState(pos, LEAVES, 2);
        }
    }

    private static void growTrunk(FeatureWorld world, Random random, BlockPos pos, boolean growVines,
                                  Direction side, Direction end) {
        if (!VanillaTreePlacement.replaceable(world.getBlockState(pos))) return;
        world.setBlockState(pos, LOG, 2);
        if (growVines) {
            placeVine(world, random, pos.relative(side), side.getOpposite());
            placeVine(world, random, pos.relative(end), end.getOpposite());
        }
    }

    private static void placeVine(FeatureWorld world, Random random, BlockPos pos, Direction attachedFace) {
        if (random.nextInt(3) > 0 && world.getBlockState(pos).isAir()) {
            world.setBlockState(pos, Blocks.VINE.defaultBlockState()
                    .setValue(VineBlock.getPropertyForFace(attachedFace), true), 2);
        }
    }
}
