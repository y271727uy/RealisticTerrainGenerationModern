package rtgm.y271727uy.worldgen.terrain;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.ClimateRidges;

@GameTestHolder(RTGMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LavaCaveLandmarkTests {
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void lavaCaveChamberAndBranch(GameTestHelper helper) {
        var level = helper.getLevel();
        var noise = ((ClimateRidges) level.getChunkSource().randomState().sampler().weirdness()).noise();
        // Continental cave centre and a nearby Voronoi edge for seed 123456789.
        var centre = new BlockPos(1277, 25, 1633);
        var branch = new BlockPos(1140, 25, 1621);
        var centreColumn = noise.columns(centre.getX(), centre.getZ()).lavaCave(centre.getX(), centre.getZ());
        var branchColumn = noise.columns(branch.getX(), branch.getZ()).lavaCave(branch.getX(), branch.getZ());
        helper.assertTrue(centreColumn != null && centreColumn.distance() < 1f, "Expected a lava cave centre");
        helper.assertTrue(branchColumn != null && branchColumn.distance() > 88f,
                "Expected a tunnel beyond the main chamber");

        var centreChunkPos = new ChunkPos(centre);
        var centreChunk = level.getChunk(centreChunkPos.x, centreChunkPos.z, ChunkStatus.CARVERS, true);
        helper.assertTrue(centreChunk.getBlockState(centre).is(Blocks.LAVA) && centreChunk.getFluidState(centre).isSource(),
                "The chamber has no lava lake at Y=25");
        for (int y = 26; y <= 95; y++) {
            var position = centre.atY(y);
            helper.assertTrue(centreChunk.getBlockState(position).isAir(), "Blocked chamber or shaft at " + position);
        }

        var branchChunkPos = new ChunkPos(branch);
        var branchChunk = level.getChunk(branchChunkPos.x, branchChunkPos.z, ChunkStatus.CARVERS, true);
        helper.assertTrue(branchChunk.getBlockState(branch).is(Blocks.LAVA) && branchChunk.getFluidState(branch).isSource(),
                "The branch has no lava channel at Y=25");
        helper.assertTrue(branchChunk.getBlockState(branch.atY(29)).isAir(), "The branch section was not excavated");
        var decorated = level.getChunk(centreChunkPos.x, centreChunkPos.z, ChunkStatus.FEATURES, true);
        helper.assertTrue(decorated.getFluidState(centre).isSource(), "Decoration broke the lava chamber");
        helper.succeed();
    }
}
