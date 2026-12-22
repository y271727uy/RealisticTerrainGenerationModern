package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Plains' ThisOrThat helper and Robur oak/birch batch, using source defaults. */
public final class PlainsTrees {
    private PlainsTrees() {}

    public static void decorate(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk, boolean village) {
        boolean birch = random.nextInt(4) == 0;
        float distribution = noise.simplexInstance(9).noise2f((chunk.getMinBlockX() + 8) / 100f,
                (chunk.getMinBlockZ() + 8) / 100f) * 6f + 0.8f;
        int loops = TreeDensity.attempts(1, world, random);
        if (loops < 1 || village) return;
        BlockPos[] positions = new BlockPos[loops];
        int count = 0;
        for (int attempts = 0; attempts < loops * 2 && count < loops; attempts++) {
            int x = chunk.getMinBlockX() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + random.nextInt(16);
            int y = world.surfaceY(x, z);
            if (y < 63 || y > 230) continue;
            if (!(distribution > 0.4f && random.nextInt(48) == 0)) continue;
            positions[count++] = new BlockPos(x, y, z);
        }
        for (int i = 0; i < count; i++) {
            TreeRTGQuercusRobur tree = new TreeRTGQuercusRobur();
            tree.setLogBlock((birch ? Blocks.BIRCH_LOG : Blocks.OAK_LOG).defaultBlockState());
            tree.setLeavesBlock((birch ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES).defaultBlockState());
            tree.setTrunkSize(3 + random.nextInt(3));
            tree.setCrownSize(7 + random.nextInt(3));
            tree.generate(world, random, positions[i]);
        }
    }
}
